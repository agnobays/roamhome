package app.roamhome.operations;

import app.roamhome.agreement.AgreementService;
import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserRole;
import app.roamhome.notification.NotificationService;
import app.roamhome.pricing.PriceBreakdown;
import app.roamhome.pricing.PricingEngineService;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyAvailabilityBlockRepository;
import app.roamhome.property.PropertyRepository;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class OperationsAndReviewsController {

    private final BookingRepository bookingRepo;
    private final PropertyRepository propertyRepo;
    private final PropertyAvailabilityBlockRepository blockRepo;
    private final PricingEngineService pricingEngine;
    private final AgreementService agreementService;
    private final BookingExtensionRepository extensionRepo;
    private final WaitlistEntryRepository waitlistRepo;
    private final ConditionReportRepository conditionRepo;
    private final MaintenanceRequestRepository maintenanceRepo;
    private final ReviewRepository reviewRepo;
    private final TrustPassportCorrectionRepository correctionRepo;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public OperationsAndReviewsController(BookingRepository bookingRepo,
                                          PropertyRepository propertyRepo,
                                          PropertyAvailabilityBlockRepository blockRepo,
                                          PricingEngineService pricingEngine,
                                          AgreementService agreementService,
                                          BookingExtensionRepository extensionRepo,
                                          WaitlistEntryRepository waitlistRepo,
                                          ConditionReportRepository conditionRepo,
                                          MaintenanceRequestRepository maintenanceRepo,
                                          ReviewRepository reviewRepo,
                                          TrustPassportCorrectionRepository correctionRepo,
                                          AuditService auditService,
                                          NotificationService notificationService,
                                          ObjectMapper objectMapper) {
        this.bookingRepo = bookingRepo;
        this.propertyRepo = propertyRepo;
        this.blockRepo = blockRepo;
        this.pricingEngine = pricingEngine;
        this.agreementService = agreementService;
        this.extensionRepo = extensionRepo;
        this.waitlistRepo = waitlistRepo;
        this.conditionRepo = conditionRepo;
        this.maintenanceRepo = maintenanceRepo;
        this.reviewRepo = reviewRepo;
        this.correctionRepo = correctionRepo;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    public record RequestExtensionPayload(@NotNull LocalDate newCheckOutDate) {}
    public record DecideExtensionPayload(@NotBlank String decision, String note) {}

    public record JoinWaitlistPayload(
            @NotNull UUID propertyId,
            @NotNull LocalDate desiredCheckIn,
            @Min(14) int desiredDurationDays,
            @Min(1) int occupancy,
            String contactPreference
    ) {}

    public record CreateConditionReportPayload(
            @NotNull UUID bookingId,
            @NotBlank String reportType, // CHECK_IN or CHECK_OUT
            @NotNull List<Map<String, Object>> rooms,
            List<Map<String, Object>> damageAllegations
    ) {}
    public record AcknowledgeReportPayload(String disagreementNote) {}

    public record CreateMaintenancePayload(
            @NotNull UUID propertyId,
            UUID bookingId,
            @NotBlank String category,
            String urgency,
            @NotBlank String description,
            String preferredAccessTimes
    ) {}
    public record UpdateMaintenancePayload(
            String status,
            String contractorName,
            Long estimatedCostCents,
            Long finalCostCents,
            String resolutionNote
    ) {}

    public record CreateReviewPayload(
            @NotNull UUID bookingId,
            @Min(1) @Max(5) int overallRating,
            Map<String, Integer> ratingsBreakdown,
            @NotBlank String comment
    ) {}
    public record ReviewResponsePayload(@NotBlank String response) {}
    public record FlagReviewPayload(String reason) {}
    public record ModerateReviewPayload(@NotBlank String status, String note) {}

    public record PassportCorrectionPayload(@NotBlank String fieldReference, @NotBlank String reason) {}
    public record ResolveCorrectionPayload(@NotBlank String status, String resolutionNote) {}

    // --- 1. Stay Extensions ---

    @GetMapping("/bookings/{bookingId}/extensions")
    public List<BookingExtension> listExtensions(@PathVariable UUID bookingId,
                                                 @AuthenticationPrincipal AuthenticatedUser user) {
        Booking booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        Property prop = propertyRepo.findById(booking.getPropertyId()).orElseThrow();
        boolean allowed = user.hasRole(UserRole.ADMIN)
                || booking.getTenantId().equals(user.id())
                || prop.getLandlordId().equals(user.id());
        if (!allowed) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised to view extensions.");
        }
        return extensionRepo.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    @PostMapping("/bookings/{bookingId}/extensions")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public BookingExtension requestExtension(@PathVariable UUID bookingId,
                                             @AuthenticationPrincipal AuthenticatedUser user,
                                             @Valid @RequestBody RequestExtensionPayload req) {
        Booking booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        if (!booking.getTenantId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the tenant may request an extension.");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Extensions are only available for confirmed or active stays.");
        }
        if (!req.newCheckOutDate().isAfter(booking.getCheckOutDate())) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_EXTENSION_DATE",
                    "Requested new check-out date must be after current check-out date.");
        }

        Property prop = propertyRepo.findById(booking.getPropertyId()).orElseThrow();
        if (bookingRepo.existsOverlappingBooking(
                prop.getId(), booking.getCheckOutDate(), req.newCheckOutDate(),
                EnumSet.of(BookingStatus.PAYMENT_PENDING_HOLD, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN),
                booking.getId())
                || blockRepo.existsOverlappingBlock(prop.getId(), booking.getCheckOutDate(), req.newCheckOutDate())) {
            throw new DomainException(HttpStatus.CONFLICT, "EXTENSION_DATES_UNAVAILABLE",
                    "Requested extension dates are not available.");
        }

        PriceBreakdown recalculated = pricingEngine.calculate(prop, booking.getCheckInDate(), req.newCheckOutDate());
        int extraDays = (int) ChronoUnit.DAYS.between(booking.getCheckOutDate(), req.newCheckOutDate());
        long addedAccommodation = Math.max(0L, recalculated.accommodationAmountCents() - booking.getAccommodationAmountCents());
        long addedFee = Math.max(0L, recalculated.platformFeeCents() - booking.getPlatformFeeCents());

        BookingExtension ext = new BookingExtension(
                UUID.randomUUID(), bookingId, req.newCheckOutDate(), extraDays, addedAccommodation, addedFee
        );
        extensionRepo.save(ext);
        notificationService.dispatch(
                prop.getLandlordId(),
                "EXTENSION_REQUESTED",
                "Stay extension requested for " + prop.getTitle(),
                "Tenant requested " + extraDays + " additional days through " + req.newCheckOutDate() + "."
        );
        return ext;
    }

    @PostMapping("/extensions/{extensionId}/decide")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    @Transactional
    public BookingExtension decideExtension(@PathVariable UUID extensionId,
                                            @AuthenticationPrincipal AuthenticatedUser actor,
                                            @Valid @RequestBody DecideExtensionPayload req) {
        BookingExtension ext = extensionRepo.findById(extensionId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EXTENSION_NOT_FOUND", "Extension not found."));
        Booking booking = bookingRepo.findById(ext.getBookingId()).orElseThrow();
        Property prop = propertyRepo.findById(booking.getPropertyId()).orElseThrow();
        if (!actor.hasRole(UserRole.ADMIN) && !prop.getLandlordId().equals(actor.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not property landlord.");
        }

        String decision = req.decision().trim().toUpperCase();
        if ("APPROVE".equals(decision)) {
            ext.decide("APPROVED", req.note());
            int newTotalDays = (int) ChronoUnit.DAYS.between(booking.getCheckInDate(), ext.getRequestedNewCheckout());
            booking.applyApprovedExtension(ext.getRequestedNewCheckout(), newTotalDays,
                    ext.getAddedAccommodationCents(), ext.getAddedPlatformFeeCents());
            bookingRepo.save(booking);
            agreementService.issueAgreement(booking, prop, "EXTENSION_ADDENDUM");
        } else {
            ext.decide("DECLINED", req.note());
        }
        extensionRepo.save(ext);
        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "BOOKING_EXTENSION_" + ext.getStatus(), "BookingExtension", ext.getId().toString(), "{}");
        notificationService.dispatch(
                booking.getTenantId(),
                "BOOKING_EXTENSION_" + ext.getStatus(),
                "Stay extension " + ext.getStatus().toLowerCase() + " for " + prop.getTitle(),
                "Your request to extend check-out to " + ext.getRequestedNewCheckout() + " was " + ext.getStatus().toLowerCase() + "."
        );
        return ext;
    }

    // --- 2. Priority Waitlist (does not reserve/guarantee a booking) ---

    @PostMapping("/waitlist")
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistEntry joinWaitlist(@AuthenticationPrincipal AuthenticatedUser user,
                                      @Valid @RequestBody JoinWaitlistPayload req) {
        WaitlistEntry entry = new WaitlistEntry(
                UUID.randomUUID(), req.propertyId(), user.id(),
                req.desiredCheckIn(), req.desiredDurationDays(), req.occupancy(), req.contactPreference()
        );
        return waitlistRepo.save(entry);
    }

    @GetMapping("/waitlist/mine")
    public List<WaitlistEntry> myWaitlist(@AuthenticationPrincipal AuthenticatedUser user) {
        return waitlistRepo.findByUserIdOrderByCreatedAtDesc(user.id());
    }

    @PostMapping("/waitlist/{id}/leave")
    public WaitlistEntry leaveWaitlist(@PathVariable UUID id,
                                       @AuthenticationPrincipal AuthenticatedUser user) {
        WaitlistEntry entry = waitlistRepo.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "WAITLIST_NOT_FOUND", "Entry not found."));
        if (!entry.getUserId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised.");
        }
        entry.leave();
        return waitlistRepo.save(entry);
    }

    // --- 3. Check-in / Check-out Condition Reports ---

    @PostMapping("/condition-reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ConditionReport createConditionReport(@AuthenticationPrincipal AuthenticatedUser user,
                                                 @Valid @RequestBody CreateConditionReportPayload req) {
        Booking booking = bookingRepo.findById(req.bookingId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        ConditionReport report = new ConditionReport(
                UUID.randomUUID(), booking.getId(), booking.getPropertyId(),
                req.reportType().toUpperCase(),
                toJson(req.rooms()),
                toJson(req.damageAllegations() != null ? req.damageAllegations() : List.of()),
                user.id()
        );
        return conditionRepo.save(report);
    }

    @PostMapping("/condition-reports/{id}/acknowledge")
    public ConditionReport acknowledgeReport(@PathVariable UUID id,
                                             @AuthenticationPrincipal AuthenticatedUser user,
                                             @RequestBody(required = false) AcknowledgeReportPayload req) {
        ConditionReport report = conditionRepo.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", "Report not found."));
        Booking booking = bookingRepo.findById(report.getBookingId()).orElseThrow();
        boolean isTenant = booking.getTenantId().equals(user.id());
        report.acknowledge(isTenant, req != null ? req.disagreementNote() : null);
        return conditionRepo.save(report);
    }

    @GetMapping("/condition-reports/booking/{bookingId}")
    public List<ConditionReport> reportsForBooking(@PathVariable UUID bookingId) {
        return conditionRepo.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    // --- 4. Maintenance Requests ---

    @PostMapping("/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceRequest createMaintenance(@AuthenticationPrincipal AuthenticatedUser user,
                                                @Valid @RequestBody CreateMaintenancePayload req) {
        MaintenanceRequest mr = new MaintenanceRequest(
                UUID.randomUUID(), req.propertyId(), req.bookingId(), user.id(),
                req.category(), req.urgency(), req.description(), req.preferredAccessTimes()
        );
        maintenanceRepo.save(mr);
        propertyRepo.findById(req.propertyId()).ifPresent(prop ->
                notificationService.dispatch(
                        prop.getLandlordId(),
                        "MAINTENANCE_REQUESTED",
                        "New maintenance request (" + mr.getUrgency() + ") for " + prop.getTitle(),
                        mr.getCategory().replace('_', ' ') + ": " + mr.getDescription()
                )
        );
        return mr;
    }

    @PostMapping("/maintenance/{id}/update")
    public MaintenanceRequest updateMaintenance(@PathVariable UUID id,
                                                @AuthenticationPrincipal AuthenticatedUser user,
                                                @RequestBody UpdateMaintenancePayload req) {
        MaintenanceRequest mr = maintenanceRepo.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MAINTENANCE_NOT_FOUND", "Request not found."));
        mr.updateProgress(req.status(), req.contractorName(), req.estimatedCostCents(),
                req.finalCostCents(), req.resolutionNote());
        maintenanceRepo.save(mr);

        UUID notifyTarget = mr.getRequesterId().equals(user.id())
                ? propertyRepo.findById(mr.getPropertyId()).map(Property::getLandlordId).orElse(mr.getRequesterId())
                : mr.getRequesterId();
        notificationService.dispatch(
                notifyTarget,
                "MAINTENANCE_UPDATED",
                "Maintenance ticket updated (" + mr.getStatus() + ")",
                req.resolutionNote() != null && !req.resolutionNote().isBlank()
                        ? req.resolutionNote()
                        : "Maintenance ticket status changed to " + mr.getStatus() + "."
        );
        return mr;
    }

    @GetMapping("/maintenance/mine")
    public List<MaintenanceRequest> myMaintenance(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user.hasRole(UserRole.LANDLORD) || user.hasRole(UserRole.ADMIN)) {
            List<UUID> propIds = propertyRepo.findByLandlordIdOrderByCreatedAtDesc(user.id())
                    .stream().map(Property::getId).toList();
            if (!propIds.isEmpty()) {
                return maintenanceRepo.findByPropertyIdInOrderByCreatedAtDesc(propIds);
            }
        }
        return maintenanceRepo.findByRequesterIdOrderByCreatedAtDesc(user.id());
    }

    // --- 5. Two-Way Reviews (strictly AFTER COMPLETED booking) ---

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review submitReview(@AuthenticationPrincipal AuthenticatedUser user,
                               @Valid @RequestBody CreateReviewPayload req) {
        Booking booking = bookingRepo.findById(req.bookingId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new DomainException(HttpStatus.CONFLICT, "BOOKING_NOT_COMPLETED",
                    "Two-way reviews are only permitted after a genuine completed booking.");
        }

        Property prop = propertyRepo.findById(booking.getPropertyId()).orElseThrow();
        String direction;
        UUID revieweeId;
        if (booking.getTenantId().equals(user.id())) {
            direction = "TENANT_TO_PROPERTY";
            revieweeId = prop.getLandlordId();
        } else if (prop.getLandlordId().equals(user.id())) {
            direction = "LANDLORD_TO_TENANT";
            revieweeId = booking.getTenantId();
        } else {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only booking participants can review.");
        }

        if (reviewRepo.existsByBookingIdAndReviewDirection(booking.getId(), direction)) {
            throw new DomainException(HttpStatus.CONFLICT, "REVIEW_ALREADY_SUBMITTED",
                    "A review has already been submitted for this completed booking.");
        }

        Review review = new Review(
                UUID.randomUUID(), booking.getId(), prop.getId(), user.id(), revieweeId,
                direction, req.overallRating(),
                toJson(req.ratingsBreakdown() != null ? req.ratingsBreakdown() : Map.of()),
                req.comment().trim()
        );
        reviewRepo.save(review);
        notificationService.dispatch(
                revieweeId,
                "REVIEW_RECEIVED",
                "New " + req.overallRating() + "-star verified stay review",
                "A verified stay review was published for " + prop.getTitle() + "."
        );
        return review;
    }

    @GetMapping("/reviews/property/{propertyId}")
    public List<Review> propertyReviews(@PathVariable UUID propertyId) {
        return reviewRepo.findByPropertyIdAndModerationStatusOrderByCreatedAtDesc(propertyId, "PUBLISHED");
    }

    @PostMapping("/reviews/{reviewId}/respond")
    public Review respondToReview(@PathVariable UUID reviewId,
                                  @AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody ReviewResponsePayload req) {
        Review review = reviewRepo.findById(reviewId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found."));
        if (!review.getRevieweeId().equals(user.id()) && !user.hasRole(UserRole.ADMIN)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the reviewed party may respond.");
        }
        review.setPublicResponse(req.response().trim());
        return reviewRepo.save(review);
    }

    @PostMapping("/reviews/{reviewId}/flag")
    public Review flagReview(@PathVariable UUID reviewId,
                             @AuthenticationPrincipal AuthenticatedUser user,
                             @RequestBody(required = false) FlagReviewPayload req) {
        Review review = reviewRepo.findById(reviewId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found."));
        review.setModerationStatus("FLAGGED");
        reviewRepo.save(review);
        auditService.record(user.id(), user.email(), user.roles().toString(),
                "REVIEW_FLAGGED", "Review", review.getId().toString(),
                "{\"reason\":\"" + (req != null && req.reason() != null ? req.reason().replace("\"", "'") : "Reported by member") + "\"}");
        return review;
    }

    @GetMapping("/admin/reviews")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public List<Review> allReviewsForModeration() {
        return reviewRepo.findAll();
    }

    @PostMapping("/admin/reviews/{reviewId}/moderate")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public Review moderateReview(@PathVariable UUID reviewId,
                                 @AuthenticationPrincipal AuthenticatedUser admin,
                                 @Valid @RequestBody ModerateReviewPayload req) {
        Review review = reviewRepo.findById(reviewId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Review not found."));
        String status = req.status().trim().toUpperCase();
        if (!List.of("PUBLISHED", "FLAGGED", "HIDDEN").contains(status)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_MODERATION_STATUS",
                    "Status must be PUBLISHED, FLAGGED, or HIDDEN.");
        }
        review.setModerationStatus(status);
        reviewRepo.save(review);
        auditService.record(admin.id(), admin.email(), admin.roles().toString(),
                "REVIEW_MODERATED_" + status, "Review", review.getId().toString(),
                "{\"note\":\"" + (req.note() != null ? req.note().replace("\"", "'") : "") + "\"}");
        return review;
    }

    @GetMapping("/admin/waitlist")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public List<WaitlistEntry> allWaitlistEntries() {
        return waitlistRepo.findAll();
    }

    @GetMapping("/admin/maintenance")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public List<MaintenanceRequest> allMaintenanceRequests() {
        return maintenanceRepo.findAll();
    }

    // --- 6. Trust Passport Correction / Challenge Request ---

    @PostMapping("/trust-passport/corrections")
    @ResponseStatus(HttpStatus.CREATED)
    public TrustPassportCorrection requestCorrection(@AuthenticationPrincipal AuthenticatedUser user,
                                                     @Valid @RequestBody PassportCorrectionPayload req) {
        TrustPassportCorrection c = new TrustPassportCorrection(
                UUID.randomUUID(), user.id(), req.fieldReference(), req.reason()
        );
        return correctionRepo.save(c);
    }

    @GetMapping("/trust-passport/corrections/mine")
    public List<TrustPassportCorrection> myCorrections(@AuthenticationPrincipal AuthenticatedUser user) {
        return correctionRepo.findByTenantIdOrderByCreatedAtDesc(user.id());
    }

    @GetMapping("/admin/trust-passport/corrections")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public List<TrustPassportCorrection> allCorrections() {
        return correctionRepo.findAll();
    }

    @PostMapping("/admin/trust-passport/corrections/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public TrustPassportCorrection resolveCorrection(@PathVariable UUID id,
                                                     @AuthenticationPrincipal AuthenticatedUser staff,
                                                     @Valid @RequestBody ResolveCorrectionPayload req) {
        TrustPassportCorrection c = correctionRepo.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CORRECTION_NOT_FOUND", "Correction not found."));
        c.resolve(req.status(), req.resolutionNote());
        correctionRepo.save(c);
        auditService.record(staff.id(), staff.email(), staff.roles().toString(),
                "TRUST_PASSPORT_CORRECTION_" + c.getStatus(), "TrustPassportCorrection", c.getId().toString(), "{}");
        notificationService.dispatch(
                c.getTenantId(),
                "TRUST_PASSPORT_CORRECTION_UPDATED",
                "Trust Passport correction update (" + c.getStatus() + ")",
                req.resolutionNote() != null ? req.resolutionNote() : "Your correction request was reviewed."
        );
        return c;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
