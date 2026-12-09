package app.roamhome.booking;

import app.roamhome.agreement.AgreementService;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.common.RoamHomeProperties;
import app.roamhome.identity.UserRole;
import app.roamhome.notification.NotificationService;
import app.roamhome.operations.WaitlistEntry;
import app.roamhome.operations.WaitlistEntryRepository;
import app.roamhome.pricing.PriceBreakdown;
import app.roamhome.pricing.PricingEngineService;
import app.roamhome.property.ListingStatus;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyAvailabilityBlockRepository;
import app.roamhome.property.PropertyRepository;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class BookingService {

    private static final Set<BookingStatus> BLOCKING_STATUSES = EnumSet.of(
            BookingStatus.PAYMENT_PENDING_HOLD,
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN
    );

    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyAvailabilityBlockRepository blockRepository;
    private final AgreementService agreementService;
    private final PricingEngineService pricingEngine;
    private final RoamHomeProperties properties;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final WaitlistEntryRepository waitlistRepository;
    private final ObjectMapper objectMapper;

    public BookingService(BookingRepository bookingRepository,
                          PropertyRepository propertyRepository,
                          PropertyAvailabilityBlockRepository blockRepository,
                          AgreementService agreementService,
                          PricingEngineService pricingEngine,
                          RoamHomeProperties properties,
                          AuditService auditService,
                          NotificationService notificationService,
                          WaitlistEntryRepository waitlistRepository,
                          ObjectMapper objectMapper) {
        this.bookingRepository = bookingRepository;
        this.propertyRepository = propertyRepository;
        this.blockRepository = blockRepository;
        this.agreementService = agreementService;
        this.pricingEngine = pricingEngine;
        this.properties = properties;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.waitlistRepository = waitlistRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Booking createRequest(AuthenticatedUser tenant,
                                 UUID propertyId,
                                 LocalDate checkIn,
                                 LocalDate checkOut,
                                 int guestsCount,
                                 String tenantNote) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND",
                        "Property not found."));

        if (property.getListingStatus() != ListingStatus.ACTIVE) {
            throw new DomainException(HttpStatus.CONFLICT, "LISTING_NOT_BOOKABLE",
                    "This property is not currently active for bookings.");
        }
        if (guestsCount < 1 || guestsCount > property.getMaxOccupancy()) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "OCCUPANCY_EXCEEDED",
                    "Guest count must be between 1 and " + property.getMaxOccupancy() + ".");
        }

        // Enforces >= 14 consecutive calendar days server-side & computes immutable snapshot
        PriceBreakdown quote = pricingEngine.calculate(property, checkIn, checkOut);

        if (bookingRepository.existsOverlappingBooking(propertyId, checkIn, checkOut, BLOCKING_STATUSES, null)) {
            throw new DomainException(HttpStatus.CONFLICT, "DATES_UNAVAILABLE",
                    "The selected dates overlap with an existing confirmed stay or active payment hold.");
        }
        if (blockRepository.existsOverlappingBlock(propertyId, checkIn, checkOut)) {
            throw new DomainException(HttpStatus.CONFLICT, "DATES_BLOCKED",
                    "The selected dates overlap with dates blocked by the landlord.");
        }

        BookingStatus initialStatus = property.isInstantBookEnabled()
                ? BookingStatus.PAYMENT_PENDING_HOLD
                : BookingStatus.AWAITING_LANDLORD;

        Booking booking = new Booking(
                UUID.randomUUID(),
                propertyId,
                tenant.id(),
                checkIn,
                checkOut,
                quote.stayDays(),
                guestsCount,
                initialStatus,
                quote.currency(),
                quote.pricingMode(),
                quote.accommodationAmountCents(),
                quote.platformFeeCents(),
                quote.cleaningFeeCents(),
                quote.depositAmountCents(),
                quote.totalDueCents(),
                serializeSnapshot(quote),
                tenantNote
        );

        if (initialStatus == BookingStatus.PAYMENT_PENDING_HOLD) {
            booking.transitionTo(BookingStatus.PAYMENT_PENDING_HOLD, null,
                    Instant.now().plus(properties.booking().defaultHoldHours(), ChronoUnit.HOURS));
        }

        bookingRepository.save(booking);

        auditService.record(tenant.id(), tenant.email(), tenant.roles().toString(),
                "BOOKING_REQUESTED", "Booking", booking.getId().toString(),
                "{\"propertyId\":\"" + propertyId + "\",\"stayDays\":" + quote.stayDays()
                        + ",\"totalDueCents\":" + quote.totalDueCents() + "}");

        notificationService.dispatch(
                property.getLandlordId(),
                "BOOKING_REQUESTED",
                "New " + quote.stayDays() + "-day stay request for " + property.getTitle(),
                tenant.fullName() + " requested " + checkIn + " to " + checkOut
                        + " (" + quote.stayDays() + " days)."
        );

        return booking;
    }

    @Transactional
    public Booking landlordDecision(AuthenticatedUser actor,
                                    UUID bookingId,
                                    String decision,
                                    String note) {
        return landlordDecision(actor, bookingId, decision, note, null, null);
    }

    @Transactional
    public Booking landlordDecision(AuthenticatedUser actor,
                                    UUID bookingId,
                                    String decision,
                                    String note,
                                    LocalDate proposedCheckIn,
                                    LocalDate proposedCheckOut) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking not found."));
        Property property = propertyRepository.findById(booking.getPropertyId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND",
                        "Property not found."));

        if (!actor.hasRole(UserRole.ADMIN) && !property.getLandlordId().equals(actor.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_PROPERTY_LANDLORD",
                    "Only the property landlord or an administrator can decide on this booking.");
        }

        if (booking.getStatus() != BookingStatus.AWAITING_LANDLORD
                && booking.getStatus() != BookingStatus.MORE_INFO_REQUESTED) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Booking cannot be decided in state: " + booking.getStatus());
        }

        switch (decision.toUpperCase()) {
            case "ACCEPT" -> {
                if (bookingRepository.existsOverlappingBooking(
                        booking.getPropertyId(), booking.getCheckInDate(), booking.getCheckOutDate(),
                        BLOCKING_STATUSES, booking.getId())) {
                    throw new DomainException(HttpStatus.CONFLICT, "DATES_OVERLAP",
                            "Cannot accept: dates overlap with another confirmed booking or active hold.");
                }
                Instant holdExpiry = Instant.now().plus(properties.booking().defaultHoldHours(), ChronoUnit.HOURS);
                booking.transitionTo(BookingStatus.PAYMENT_PENDING_HOLD, note, holdExpiry);
            }
            case "DECLINE" -> booking.transitionTo(BookingStatus.DECLINED, note, null);
            case "REQUEST_INFO" -> booking.transitionTo(BookingStatus.MORE_INFO_REQUESTED, note, null);
            case "PROPOSE_ALTERNATIVE_DATES" -> {
                pricingEngine.validateDates(property, proposedCheckIn, proposedCheckOut);
                String proposalNote = (note != null && !note.isBlank() ? note + " " : "")
                        + "(Proposed dates: " + proposedCheckIn + " to " + proposedCheckOut + ")";
                booking.proposeAlternativeDates(proposedCheckIn, proposedCheckOut, proposalNote);
            }
            default -> throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                    "Decision must be ACCEPT, DECLINE, REQUEST_INFO, or PROPOSE_ALTERNATIVE_DATES.");
        }

        bookingRepository.save(booking);
        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "BOOKING_DECISION_" + decision.toUpperCase(), "Booking", booking.getId().toString(),
                "{\"newStatus\":\"" + booking.getStatus().name() + "\"}");

        notificationService.dispatch(
                booking.getTenantId(),
                "BOOKING_DECISION_" + decision.toUpperCase(),
                "Booking update for " + property.getTitle() + ": " + booking.getStatus().name().replace('_', ' '),
                note != null && !note.isBlank()
                        ? note
                        : "Landlord updated your stay request (" + booking.getCheckInDate() + " to " + booking.getCheckOutDate() + ")."
        );
        return booking;
    }

    @Transactional
    public Booking confirmPayment(AuthenticatedUser actor, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking not found."));

        if (!actor.hasRole(UserRole.ADMIN) && !booking.getTenantId().equals(actor.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised to confirm this booking.");
        }
        if (booking.getStatus() != BookingStatus.PAYMENT_PENDING_HOLD) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Booking must be in PAYMENT_PENDING_HOLD to confirm payment.");
        }
        if (booking.getHoldExpiresAt() != null && Instant.now().isAfter(booking.getHoldExpiresAt())) {
            booking.transitionTo(BookingStatus.EXPIRED, "Payment hold expired", null);
            bookingRepository.save(booking);
            throw new DomainException(HttpStatus.CONFLICT, "HOLD_EXPIRED",
                    "The temporary payment hold has expired. Please submit a new request.");
        }
        if (bookingRepository.existsOverlappingBooking(
                booking.getPropertyId(), booking.getCheckInDate(), booking.getCheckOutDate(),
                BLOCKING_STATUSES, booking.getId())) {
            throw new DomainException(HttpStatus.CONFLICT, "DATES_OVERLAP",
                    "Selected dates are no longer available.");
        }

        booking.transitionTo(BookingStatus.CONFIRMED, null, null);
        bookingRepository.save(booking);

        propertyRepository.findById(booking.getPropertyId())
                .ifPresent(prop -> {
                    agreementService.issueAgreement(booking, prop, "INITIAL");
                    notificationService.dispatch(
                            prop.getLandlordId(),
                            "BOOKING_CONFIRMED",
                            "Booking confirmed for " + prop.getTitle(),
                            "Payment received for " + booking.getCheckInDate() + " to " + booking.getCheckOutDate()
                                    + " (" + booking.getStayDays() + " days)."
                    );
                });

        notificationService.dispatch(
                booking.getTenantId(),
                "BOOKING_CONFIRMED",
                "Your RoamHome stay is confirmed",
                "Booking " + booking.getId().toString().substring(0, 8) + " (" + booking.getCheckInDate()
                        + " to " + booking.getCheckOutDate() + ") is confirmed and your digital agreement is ready."
        );

        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "BOOKING_CONFIRMED", "Booking", booking.getId().toString(),
                "{\"totalDueCents\":" + booking.getTotalDueCents() + "}");
        return booking;
    }

    @Transactional
    public Booking confirmCheckIn(AuthenticatedUser actor, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        verifyParticipant(actor, booking);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Booking must be CONFIRMED before check-in.");
        }
        booking.transitionTo(BookingStatus.CHECKED_IN, null, null);
        bookingRepository.save(booking);
        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "BOOKING_CHECKED_IN", "Booking", booking.getId().toString(), "{}");
        return booking;
    }

    @Transactional
    public Booking confirmCheckOut(AuthenticatedUser actor, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        verifyParticipant(actor, booking);
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Booking must be CHECKED_IN before completing check-out.");
        }
        booking.transitionTo(BookingStatus.COMPLETED, null, null);
        bookingRepository.save(booking);
        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "BOOKING_COMPLETED", "Booking", booking.getId().toString(), "{}");

        propertyRepository.findById(booking.getPropertyId()).ifPresent(prop -> {
            notificationService.dispatch(
                    booking.getTenantId(),
                    "REVIEW_INVITATION",
                    "Share a verified review for " + prop.getTitle(),
                    "Your " + booking.getStayDays() + "-day stay is complete! Leave a verified review in your Stay Workspace."
            );
            notificationService.dispatch(
                    prop.getLandlordId(),
                    "REVIEW_INVITATION",
                    "Leave a verified tenant review for " + prop.getTitle(),
                    "Checkout is complete. Share a verified landlord review to build two-sided trust."
            );
        });
        return booking;
    }

    private void verifyParticipant(AuthenticatedUser actor, Booking booking) {
        Property prop = propertyRepository.findById(booking.getPropertyId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        boolean ok = actor.hasRole(UserRole.ADMIN)
                || booking.getTenantId().equals(actor.id())
                || prop.getLandlordId().equals(actor.id());
        if (!ok) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised for this booking.");
        }
    }

    @Transactional
    public Booking cancel(AuthenticatedUser actor, UUID bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking not found."));
        if (!actor.hasRole(UserRole.ADMIN) && !booking.getTenantId().equals(actor.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised to cancel this booking.");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.CANCELLED) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Booking cannot be cancelled in state: " + booking.getStatus());
        }
        booking.transitionTo(BookingStatus.CANCELLED, reason, null);
        bookingRepository.save(booking);
        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "BOOKING_CANCELLED", "Booking", booking.getId().toString(),
                "{\"reason\":\"" + (reason != null ? reason.replace("\"", "'") : "") + "\"}");

        // Notify active priority waitlist members that dates opened up (PRD Section 8 & 13)
        propertyRepository.findById(booking.getPropertyId()).ifPresent(prop -> {
            List<WaitlistEntry> waiting = waitlistRepository
                    .findByPropertyIdAndStatusOrderByCreatedAtAsc(prop.getId(), "ACTIVE");
            for (WaitlistEntry entry : waiting) {
                notificationService.dispatch(
                        entry.getUserId(),
                        "WAITLIST_AVAILABILITY_MATCH",
                        "Dates opened up at " + prop.getTitle(),
                        "A booking for " + booking.getCheckInDate() + " to " + booking.getCheckOutDate()
                                + " was cancelled. Submit a 14+ day request if these dates suit you (waitlist does not reserve dates)."
                );
            }
        });
        return booking;
    }

    public Booking getForParticipant(AuthenticatedUser actor, UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        verifyParticipant(actor, booking);
        return booking;
    }

    public List<Booking> listForTenant(UUID tenantId) {
        return bookingRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    public List<Booking> listForLandlord(UUID landlordId) {
        List<UUID> propertyIds = propertyRepository.findByLandlordIdOrderByCreatedAtDesc(landlordId)
                .stream().map(Property::getId).toList();
        if (propertyIds.isEmpty()) {
            return List.of();
        }
        return bookingRepository.findByPropertyIdInOrderByCreatedAtDesc(propertyIds);
    }

    private String serializeSnapshot(PriceBreakdown breakdown) {
        try {
            return objectMapper.writeValueAsString(breakdown);
        } catch (Exception e) {
            return "{}";
        }
    }
}
