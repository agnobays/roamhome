package app.roamhome.admin;

import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.common.AuditEvent;
import app.roamhome.common.AuditEventRepository;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.common.RoamHomeProperties;
import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.identity.UserRole;
import app.roamhome.operations.MaintenanceRequestRepository;
import app.roamhome.payment.LedgerEntry;
import app.roamhome.payment.LedgerEntryRepository;
import app.roamhome.payment.SubscriptionRepository;
import app.roamhome.property.ListingStatus;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import app.roamhome.safety.SafetyCaseRepository;
import app.roamhome.security.AuthenticatedUser;
import app.roamhome.verification.VerificationCaseRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AuditEventRepository auditRepository;
    private final AuditService auditService;
    private final UserAccountRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SafetyCaseRepository safetyCaseRepository;
    private final VerificationCaseRepository verificationCaseRepository;
    private final MaintenanceRequestRepository maintenanceRepository;
    private final PlatformSettingsService settingsService;
    private final RoamHomeProperties properties;

    public AdminController(AuditEventRepository auditRepository,
                           AuditService auditService,
                           UserAccountRepository userRepository,
                           PropertyRepository propertyRepository,
                           BookingRepository bookingRepository,
                           LedgerEntryRepository ledgerRepository,
                           SubscriptionRepository subscriptionRepository,
                           SafetyCaseRepository safetyCaseRepository,
                           VerificationCaseRepository verificationCaseRepository,
                           MaintenanceRequestRepository maintenanceRepository,
                           PlatformSettingsService settingsService,
                           RoamHomeProperties properties) {
        this.auditRepository = auditRepository;
        this.auditService = auditService;
        this.userRepository = userRepository;
        this.propertyRepository = propertyRepository;
        this.bookingRepository = bookingRepository;
        this.ledgerRepository = ledgerRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.safetyCaseRepository = safetyCaseRepository;
        this.verificationCaseRepository = verificationCaseRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.settingsService = settingsService;
        this.properties = properties;
    }

    public record UserSummaryDto(
            UUID id,
            String email,
            String fullName,
            Set<UserRole> roles,
            boolean emailVerified,
            boolean phoneVerified,
            boolean identityVerified,
            boolean mfaEnabled,
            String accountStatus,
            Instant createdAt
    ) {}

    public record AccountBalanceDto(
            String accountCode,
            long debitsCents,
            long creditsCents,
            long netCents
    ) {}

    public record LedgerReconciliationResponse(
            String currency,
            long totalDebitsCents,
            long totalCreditsCents,
            boolean balanced,
            int totalEntries,
            List<AccountBalanceDto> accounts
    ) {}

    public record UpdateSettingsRequest(
            Integer platformFeeBps,
            String activePromoCode,
            Integer promoDiscountBps
    ) {}

    public record UpdateUserStatusRequest(@NotBlank String accountStatus, String reason) {}

    @GetMapping("/audit-events")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditEvent> recentAuditEvents() {
        return auditRepository.findTop100ByOrderByCreatedAtDesc();
    }

    @GetMapping("/audit-events/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public AuditService.ChainVerificationResult verifyAuditChain() {
        return auditService.verifyChain();
    }

    @GetMapping("/config")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> platformConfig() {
        return Map.of(
                "minimumStayDays", properties.booking().minimumStayDays(),
                "defaultHoldHours", properties.booking().defaultHoldHours(),
                "defaultTimezone", properties.booking().defaultTimezone(),
                "defaultPlatformFeeBps", settingsService.getEffectivePlatformFeeBps(),
                "activePromoCode", settingsService.getActivePromoCode(),
                "promoDiscountBps", settingsService.getPromoDiscountBps(),
                "currency", properties.pricing().currency(),
                "customerWalletEnabled", properties.compliance().customerWalletEnabled(),
                "depositsEnabled", properties.compliance().depositsEnabled()
        );
    }

    @GetMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> getSettings() {
        return settingsService.currentSettings();
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateSettings(@AuthenticationPrincipal AuthenticatedUser admin,
                                              @RequestBody UpdateSettingsRequest req) {
        if (req.platformFeeBps() != null && (req.platformFeeBps() < 0 || req.platformFeeBps() > 3000)) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_FEE_BPS",
                    "Platform fee bps must be between 0 and 3000 (0% - 30%).");
        }
        Map<String, Object> updated = settingsService.updateSettings(
                req.platformFeeBps(), req.activePromoCode(), req.promoDiscountBps(), admin.id());
        auditService.record(admin.id(), admin.email(), admin.roles().toString(),
                "PLATFORM_SETTINGS_UPDATED", "PlatformSettings", "global",
                "{\"platformFeeBps\":" + updated.get("platformFeeBps") + "}");
        return updated;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserSummaryDto> listUsers() {
        return userRepository.findAll().stream()
                .map(u -> new UserSummaryDto(
                        u.getId(), u.getEmail(), u.getFullName(), u.getRoles(),
                        u.isEmailVerified(), u.isPhoneVerified(), u.isIdentityVerified(),
                        u.isMfaEnabled(), u.getAccountStatus(), u.getCreatedAt()
                ))
                .toList();
    }

    @PostMapping("/users/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public UserSummaryDto updateUserStatus(@PathVariable UUID userId,
                                           @AuthenticationPrincipal AuthenticatedUser admin,
                                           @Valid @RequestBody UpdateUserStatusRequest req) {
        String normalized = req.accountStatus().trim().toUpperCase();
        if (!Set.of("ACTIVE", "RESTRICTED", "SUSPENDED").contains(normalized)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_ACCOUNT_STATUS",
                    "Status must be ACTIVE, RESTRICTED, or SUSPENDED.");
        }
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        user.setAccountStatus(normalized);
        userRepository.save(user);

        auditService.record(admin.id(), admin.email(), admin.roles().toString(),
                "USER_ACCOUNT_STATUS_" + normalized, "UserAccount", user.getId().toString(),
                "{\"reason\":\"" + (req.reason() != null ? req.reason().replace("\"", "'") : "") + "\"}");

        return new UserSummaryDto(
                user.getId(), user.getEmail(), user.getFullName(), user.getRoles(),
                user.isEmailVerified(), user.isPhoneVerified(), user.isIdentityVerified(),
                user.isMfaEnabled(), user.getAccountStatus(), user.getCreatedAt()
        );
    }

    @GetMapping("/ledger/reconciliation")
    @PreAuthorize("hasRole('ADMIN')")
    public LedgerReconciliationResponse reconcileLedger() {
        List<LedgerEntry> entries = ledgerRepository.findAll();
        Map<String, long[]> byAccount = new LinkedHashMap<>();
        long totalDebits = 0L;
        long totalCredits = 0L;

        for (LedgerEntry entry : entries) {
            long[] bucket = byAccount.computeIfAbsent(entry.getAccountCode(), k -> new long[2]);
            if ("DEBIT".equalsIgnoreCase(entry.getEntryType())) {
                bucket[0] += entry.getAmountCents();
                totalDebits += entry.getAmountCents();
            } else {
                bucket[1] += entry.getAmountCents();
                totalCredits += entry.getAmountCents();
            }
        }

        List<AccountBalanceDto> accounts = byAccount.entrySet().stream()
                .map(e -> new AccountBalanceDto(
                        e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[1] - e.getValue()[0]))
                .toList();

        return new LedgerReconciliationResponse(
                properties.pricing().currency(),
                totalDebits,
                totalCredits,
                totalDebits == totalCredits,
                entries.size(),
                accounts
        );
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT_OPS')")
    public Map<String, Object> dashboardMetrics() {
        List<UserAccount> allUsers = userRepository.findAll();
        Map<UserRole, Long> roleCounts = new EnumMap<>(UserRole.class);
        for (UserRole role : UserRole.values()) {
            roleCounts.put(role, 0L);
        }
        long verifiedIdentityCount = 0;
        for (UserAccount u : allUsers) {
            if (u.isIdentityVerified()) verifiedIdentityCount++;
            for (UserRole r : u.getRoles()) {
                roleCounts.merge(r, 1L, Long::sum);
            }
        }

        List<Property> allProps = propertyRepository.findAll();
        long activeProps = allProps.stream().filter(p -> p.getListingStatus() == ListingStatus.ACTIVE).count();
        long pendingProps = allProps.stream().filter(p -> p.getListingStatus() == ListingStatus.PENDING_APPROVAL).count();
        long level1Props = allProps.stream().filter(Property::isPropertyDetailsVerified).count();
        long level2Props = allProps.stream().filter(Property::isPropertySafetyChecked).count();

        List<Booking> allBookings = bookingRepository.findAll();
        long confirmedOrActive = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.CHECKED_IN)
                .count();
        long completedBookings = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .count();
        long cancelledBookings = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CANCELLED)
                .count();
        double cancellationRatePct = allBookings.isEmpty() ? 0.0 : (cancelledBookings * 100.0) / allBookings.size();
        double avgStayDays = allBookings.stream().mapToInt(Booking::getStayDays).average().orElse(0.0);
        boolean minStayInvariantHeld = allBookings.stream().allMatch(b -> b.getStayDays() >= properties.booking().minimumStayDays());

        long grossAccommodationCents = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED
                        || b.getStatus() == BookingStatus.CHECKED_IN
                        || b.getStatus() == BookingStatus.COMPLETED)
                .mapToLong(Booking::getAccommodationAmountCents).sum();
        long platformFeeCents = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED
                        || b.getStatus() == BookingStatus.CHECKED_IN
                        || b.getStatus() == BookingStatus.COMPLETED)
                .mapToLong(Booking::getPlatformFeeCents).sum();

        LedgerReconciliationResponse ledger = reconcileLedger();
        long subscriptionRevenueCents = ledger.accounts().stream()
                .filter(a -> "SUBSCRIPTION_REVENUE".equals(a.accountCode()))
                .mapToLong(AccountBalanceDto::creditsCents)
                .sum();
        int activeSubscriptions = subscriptionRepository.findByStatus("ACTIVE").size();

        long openSafety = safetyCaseRepository.countByStatus("OPEN");
        long inReviewSafety = safetyCaseRepository.countByStatus("IN_REVIEW");
        long escalatedSafety = safetyCaseRepository.countByStatus("ESCALATED") + safetyCaseRepository.countByStatus("APPEALED");
        long resolvedSafety = safetyCaseRepository.countByStatus("RESOLVED") + safetyCaseRepository.countByStatus("CLOSED");
        long criticalOpenSafety = safetyCaseRepository.countBySeverityAndStatusNotIn("CRITICAL", List.of("RESOLVED", "CLOSED"));

        long totalMaintenance = maintenanceRepository.count();
        long openMaintenance = maintenanceRepository.countByStatusIn(List.of("OPEN", "APPROVED", "IN_PROGRESS", "REOPENED"));

        int pendingVerificationCases = verificationCaseRepository
                .findByStatusInOrderByCreatedAtAsc(List.of("PENDING", "UNDER_REVIEW", "MORE_INFO_REQUIRED"))
                .size();

        AuditService.ChainVerificationResult auditChain = auditService.verifyChain();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", Map.of(
                "total", allUsers.size(),
                "verifiedIdentityCount", verifiedIdentityCount,
                "byRole", roleCounts
        ));
        result.put("properties", Map.of(
                "total", allProps.size(),
                "activeCount", activeProps,
                "pendingCount", pendingProps,
                "level1DigitalVerifiedCount", level1Props,
                "level2PhysicalSafetyCheckedCount", level2Props
        ));
        result.put("bookings", Map.of(
                "total", allBookings.size(),
                "confirmedOrActiveCount", confirmedOrActive,
                "completedCount", completedBookings,
                "cancelledCount", cancelledBookings,
                "cancellationRatePct", Math.round(cancellationRatePct * 10.0) / 10.0,
                "averageStayDays", Math.round(avgStayDays * 10.0) / 10.0,
                "minimumStayInvariantHeld", minStayInvariantHeld
        ));
        result.put("financials", Map.of(
                "currency", properties.pricing().currency(),
                "grossAccommodationCents", grossAccommodationCents,
                "platformFeeRevenueCents", platformFeeCents,
                "subscriptionRevenueCents", subscriptionRevenueCents,
                "activeSubscriptionsCount", activeSubscriptions,
                "totalLedgerDebitsCents", ledger.totalDebitsCents(),
                "totalLedgerCreditsCents", ledger.totalCreditsCents(),
                "ledgerBalanced", ledger.balanced()
        ));
        result.put("safety", Map.of(
                "totalCases", safetyCaseRepository.count(),
                "openCases", openSafety,
                "inReviewCases", inReviewSafety,
                "escalatedCases", escalatedSafety,
                "resolvedCases", resolvedSafety,
                "criticalOpenCases", criticalOpenSafety
        ));
        result.put("maintenance", Map.of(
                "totalCases", totalMaintenance,
                "outstandingCases", openMaintenance
        ));
        result.put("verification", Map.of(
                "pendingCasesCount", pendingVerificationCases
        ));
        result.put("auditChain", Map.of(
                "valid", auditChain.valid(),
                "totalEvents", auditChain.totalEvents(),
                "latestHash", auditChain.latestHash()
        ));
        result.put("compliance", platformConfig());
        return result;
    }
}
