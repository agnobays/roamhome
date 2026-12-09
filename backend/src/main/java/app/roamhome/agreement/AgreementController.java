package app.roamhome.agreement;

import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserRole;
import app.roamhome.notification.NotificationService;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import app.roamhome.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/agreements")
public class AgreementController {

    private final BookingAgreementRepository agreementRepo;
    private final BookingRepository bookingRepo;
    private final PropertyRepository propertyRepo;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public AgreementController(BookingAgreementRepository agreementRepo,
                               BookingRepository bookingRepo,
                               PropertyRepository propertyRepo,
                               AuditService auditService,
                               NotificationService notificationService) {
        this.agreementRepo = agreementRepo;
        this.bookingRepo = bookingRepo;
        this.propertyRepo = propertyRepo;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @GetMapping("/booking/{bookingId}")
    public List<BookingAgreement> listForBooking(@PathVariable UUID bookingId,
                                                 @AuthenticationPrincipal AuthenticatedUser user) {
        verifyParticipant(bookingId, user);
        return agreementRepo.findByBookingIdOrderByVersionNumberDesc(bookingId);
    }

    @PostMapping("/{agreementId}/accept")
    public BookingAgreement accept(@PathVariable UUID agreementId,
                                   @AuthenticationPrincipal AuthenticatedUser user) {
        BookingAgreement agreement = agreementRepo.findById(agreementId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "AGREEMENT_NOT_FOUND",
                        "Agreement not found."));
        Booking booking = verifyParticipant(agreement.getBookingId(), user);

        if (booking.getTenantId().equals(user.id())) {
            agreement.markTenantAccepted();
        } else {
            agreement.markLandlordAccepted();
        }
        agreementRepo.save(agreement);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "AGREEMENT_ACCEPTED", "BookingAgreement", agreement.getId().toString(),
                "{\"bookingId\":\"" + booking.getId() + "\",\"version\":" + agreement.getVersionNumber() + "}");

        propertyRepo.findById(booking.getPropertyId()).ifPresent(prop -> {
            UUID recipient = booking.getTenantId().equals(user.id()) ? prop.getLandlordId() : booking.getTenantId();
            notificationService.dispatch(
                    recipient,
                    "AGREEMENT_ACCEPTED",
                    "Digital agreement v" + agreement.getVersionNumber() + " accepted",
                    user.fullName() + " accepted the digital booking agreement for " + prop.getTitle() + "."
            );
        });

        return agreement;
    }

    private Booking verifyParticipant(UUID bookingId, AuthenticatedUser user) {
        Booking booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        Property prop = propertyRepo.findById(booking.getPropertyId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        boolean allowed = user.hasRole(UserRole.ADMIN)
                || booking.getTenantId().equals(user.id())
                || prop.getLandlordId().equals(user.id());
        if (!allowed) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised to access this agreement.");
        }
        return booking;
    }
}
