package app.roamhome.trustpassport;

import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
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
    private final TrustPassportShareRepository shareRepository;
    private final AuditService auditService;

    public TrustPassportController(UserAccountRepository userRepository,
                                   BookingRepository bookingRepository,
                                   TrustPassportShareRepository shareRepository,
                                   AuditService auditService) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.shareRepository = shareRepository;
        this.auditService = auditService;
    }

    public record DisputeSummary(int openCount, int resolvedCount, int withdrawnCount, int appealedCount) {}

    public record TrustPassportResponse(
            UUID tenantId,
            String memberName,
            boolean identityVerified,
            Instant identityVerifiedAt,
            Instant memberSince,
            String accountStatus,
            int completedBookingsCount,
            int totalVerifiedStayDays,
            String rentalBehaviourSummary,
            String fairnessNotice,
            DisputeSummary disputes,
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
        UserAccount user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        List<Booking> bookings = bookingRepository.findByTenantIdOrderByCreatedAtDesc(user.getId());
        List<Booking> completed = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .toList();
        int totalDays = completed.stream().mapToInt(Booking::getStayDays).sum();

        String behaviourSummary = completed.isEmpty()
                ? "New RoamHome Member — No completed stays yet. Eligible for human review without automatic rejection."
                : completed.size() + " completed RoamHome stay(s) totaling " + totalDays + " verified days.";

        return new TrustPassportResponse(
                user.getId(),
                user.getFullName(),
                user.isIdentityVerified(),
                user.getIdentityVerifiedAt(),
                user.getCreatedAt(),
                user.getAccountStatus(),
                completed.size(),
                totalDays,
                behaviourSummary,
                "The RoamHome Trust Passport reflects verified RoamHome rental behaviour only. It is not a credit bureau score, does not expose raw ID/bank documents, and never auto-rejects new members.",
                new DisputeSummary(0, 0, 0, 0),
                shareRepository.findByTenantIdOrderByGrantedAtDesc(user.getId())
        );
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
}
