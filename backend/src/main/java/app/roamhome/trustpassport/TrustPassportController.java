package app.roamhome.trustpassport;

import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.identity.UserRole;
import app.roamhome.operations.Review;
import app.roamhome.operations.ReviewRepository;
import app.roamhome.payment.PaymentTransactionRepository;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import app.roamhome.safety.SafetyCase;
import app.roamhome.safety.SafetyCaseRepository;
import app.roamhome.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Tenant-controlled RoamHome Trust Passport (PRD Section 6).
 * Never exposes raw identity documents, bank details, or opaque automated credit scores.
 */
@RestController
@RequestMapping("/api/v1/trust-passport")
public class TrustPassportController {

    private final UserAccountRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;
    private final TrustPassportShareRepository shareRepository;
    private final SafetyCaseRepository safetyCaseRepository;
    private final ReviewRepository reviewRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final TrustPassportPdfGenerator pdfGenerator;
    private final AuditService auditService;

    public TrustPassportController(UserAccountRepository userRepository,
                                   BookingRepository bookingRepository,
                                   PropertyRepository propertyRepository,
                                   TrustPassportShareRepository shareRepository,
                                   SafetyCaseRepository safetyCaseRepository,
                                   ReviewRepository reviewRepository,
                                   PaymentTransactionRepository paymentTransactionRepository,
                                   TrustPassportPdfGenerator pdfGenerator,
                                   AuditService auditService) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.propertyRepository = propertyRepository;
        this.shareRepository = shareRepository;
        this.safetyCaseRepository = safetyCaseRepository;
        this.reviewRepository = reviewRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.pdfGenerator = pdfGenerator;
        this.auditService = auditService;
    }

    public record DisputeSummary(int openCount, int resolvedCount, int withdrawnCount, int appealedCount) {}

    public record VerifiedReviewSummary(
            UUID id,
            int overallRating,
            String comment,
            String publicResponse,
            Instant createdAt
    ) {}

    public record TrustPassportResponse(
            UUID tenantId,
            String memberName,
            boolean identityVerified,
            Instant identityVerifiedAt,
            Instant memberSince,
            String accountStatus,
            int completedBookingsCount,
            int totalVerifiedStayDays,
            int onTimePaymentsCount,
            String rentalBehaviourSummary,
            String fairnessNotice,
            DisputeSummary disputes,
            List<VerifiedReviewSummary> verifiedLandlordReviews,
            List<TrustPassportShare> activeAndHistoricalShares
    ) {}

    public record ShareRequest(
            @NotNull UUID landlordId,
            UUID bookingId,
            @NotBlank String purpose
    ) {}

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public TrustPassportResponse myPassport(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return buildPassport(currentUser.id(), true).passport();
    }

    @GetMapping("/tenant/{tenantId}")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public TrustPassportResponse viewSharedTenantPassport(@PathVariable UUID tenantId,
                                                          @AuthenticationPrincipal AuthenticatedUser actor) {
        if (!actor.hasRole(UserRole.ADMIN)) {
            boolean hasActiveShare = shareRepository.findByTenantIdOrderByGrantedAtDesc(tenantId).stream()
                    .anyMatch(s -> s.getLandlordId().equals(actor.id()) && s.getRevokedAt() == null);
            List<UUID> landlordPropIds = propertyRepository.findByLandlordIdOrderByCreatedAtDesc(actor.id())
                    .stream().map(Property::getId).toList();
            boolean hasBookingWithLandlord = !landlordPropIds.isEmpty()
                    && bookingRepository.findByPropertyIdInOrderByCreatedAtDesc(landlordPropIds).stream()
                    .anyMatch(b -> b.getTenantId().equals(tenantId));
            if (!hasActiveShare && !hasBookingWithLandlord) {
                throw new DomainException(HttpStatus.FORBIDDEN, "PASSPORT_SHARE_REQUIRED",
                        "Access to this Trust Passport requires tenant sharing consent or an active booking application.");
            }
        }
        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "TRUST_PASSPORT_VIEWED_BY_LANDLORD", "TrustPassport", tenantId.toString(), "{}");
        return buildPassport(tenantId, false).passport();
    }

    @GetMapping("/me/pdf")
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public ResponseEntity<byte[]> downloadPassportPdf(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        PassportBundle bundle = buildPassport(currentUser.id(), true);
        byte[] pdfBytes = pdfGenerator.generate(bundle.passport(), bundle.completedStays());

        auditService.record(currentUser.id(), currentUser.email(), currentUser.roles().toString(),
                "TRUST_PASSPORT_PDF_EXPORTED", "TrustPassport", currentUser.id().toString(),
                "{\"completedStays\":" + bundle.completedStays().size() + "}");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("roamhome-trust-passport-" + currentUser.id().toString().substring(0, 8) + ".pdf")
                .build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @PostMapping("/shares")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public TrustPassportShare grantShare(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                         @Valid @RequestBody ShareRequest req) {
        TrustPassportShare share = new TrustPassportShare(
                UUID.randomUUID(),
                currentUser.id(),
                req.landlordId(),
                req.bookingId(),
                req.purpose()
        );
        shareRepository.save(share);

        auditService.record(currentUser.id(), currentUser.email(), currentUser.roles().toString(),
                "TRUST_PASSPORT_SHARED", "TrustPassportShare", share.getId().toString(),
                "{\"landlordId\":\"" + req.landlordId() + "\"}");

        return share;
    }

    @PostMapping("/shares/{shareId}/revoke")
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public TrustPassportShare revokeShare(@PathVariable UUID shareId,
                                          @AuthenticationPrincipal AuthenticatedUser currentUser) {
        TrustPassportShare share = shareRepository.findById(shareId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SHARE_NOT_FOUND", "Share record not found."));
        if (!share.getTenantId().equals(currentUser.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the tenant may revoke this share.");
        }
        share.revoke();
        shareRepository.save(share);

        auditService.record(currentUser.id(), currentUser.email(), currentUser.roles().toString(),
                "TRUST_PASSPORT_SHARE_REVOKED", "TrustPassportShare", share.getId().toString(),
                "{}");
        return share;
    }

    private record PassportBundle(TrustPassportResponse passport, List<Booking> completedStays) {}

    private PassportBundle buildPassport(UUID userId, boolean includeShares) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        List<Booking> bookings = bookingRepository.findByTenantIdOrderByCreatedAtDesc(user.getId());
        List<Booking> completed = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .toList();
        int totalDays = completed.stream().mapToInt(Booking::getStayDays).sum();

        int capturedPayments = (int) paymentTransactionRepository.findByPayerUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .filter(tx -> "CAPTURED".equalsIgnoreCase(tx.getStatus()))
                .count();
        int paidStaysCount = (int) bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED
                        || b.getStatus() == BookingStatus.CHECKED_IN
                        || b.getStatus() == BookingStatus.COMPLETED)
                .count();
        int onTimePaymentsCount = Math.max(capturedPayments, paidStaysCount);

        List<SafetyCase> cases = safetyCaseRepository.findByReporterIdOrderByCreatedAtDesc(user.getId());
        int openDisputes = (int) cases.stream()
                .filter(c -> "OPEN".equals(c.getStatus()) || "IN_REVIEW".equals(c.getStatus()) || "ESCALATED".equals(c.getStatus()))
                .count();
        int resolvedDisputes = (int) cases.stream()
                .filter(c -> "RESOLVED".equals(c.getStatus()) || "CLOSED".equals(c.getStatus()))
                .count();
        int appealedDisputes = (int) cases.stream()
                .filter(c -> "APPEALED".equals(c.getStatus()))
                .count();

        List<VerifiedReviewSummary> landlordReviews = reviewRepository
                .findByRevieweeIdAndModerationStatusOrderByCreatedAtDesc(user.getId(), "PUBLISHED")
                .stream()
                .filter(r -> "LANDLORD_TO_TENANT".equals(r.getReviewDirection()))
                .map(r -> new VerifiedReviewSummary(
                        r.getId(), r.getOverallRating(), r.getComment(), r.getPublicResponse(), r.getCreatedAt()))
                .toList();

        String behaviourSummary = completed.isEmpty()
                ? "New RoamHome Member — No completed stays yet. Eligible for human review without automatic rejection."
                : completed.size() + " completed RoamHome stay(s) totaling " + totalDays + " verified days with "
                + onTimePaymentsCount + " on-time RoamHome payment(s).";

        TrustPassportResponse response = new TrustPassportResponse(
                user.getId(),
                user.getFullName(),
                user.isIdentityVerified(),
                user.getIdentityVerifiedAt(),
                user.getCreatedAt(),
                user.getAccountStatus(),
                completed.size(),
                totalDays,
                onTimePaymentsCount,
                behaviourSummary,
                "The RoamHome Trust Passport reflects verified RoamHome rental behaviour only. It is not a credit bureau score, does not expose raw ID/bank documents, and never auto-rejects new members.",
                new DisputeSummary(openDisputes, resolvedDisputes, 0, appealedDisputes),
                landlordReviews,
                includeShares ? shareRepository.findByTenantIdOrderByGrantedAtDesc(user.getId()) : List.of()
        );
        return new PassportBundle(response, completed);
    }
}
