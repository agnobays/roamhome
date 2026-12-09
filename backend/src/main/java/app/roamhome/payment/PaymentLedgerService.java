package app.roamhome.payment;

import app.roamhome.agreement.AgreementService;
import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.membership.MembershipPlan;
import app.roamhome.membership.MembershipPlanRepository;
import app.roamhome.notification.NotificationService;
import app.roamhome.operations.MaintenanceRequest;
import app.roamhome.operations.MaintenanceRequestRepository;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentLedgerService {

    private final PaymentTransactionRepository txRepo;
    private final PspWebhookEventRepository webhookRepo;
    private final LedgerEntryRepository ledgerRepo;
    private final SubscriptionRepository subscriptionRepo;
    private final MembershipPlanRepository planRepo;
    private final BookingRepository bookingRepo;
    private final PropertyRepository propertyRepo;
    private final MaintenanceRequestRepository maintenanceRepo;
    private final AgreementService agreementService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;

    public PaymentLedgerService(PaymentTransactionRepository txRepo,
                                PspWebhookEventRepository webhookRepo,
                                LedgerEntryRepository ledgerRepo,
                                SubscriptionRepository subscriptionRepo,
                                MembershipPlanRepository planRepo,
                                BookingRepository bookingRepo,
                                PropertyRepository propertyRepo,
                                MaintenanceRequestRepository maintenanceRepo,
                                AgreementService agreementService,
                                AuditService auditService,
                                NotificationService notificationService,
                                ObjectMapper objectMapper,
                                @Value("${roamhome.psp.webhook-secret:roamhome-psp-webhook-secret-za-2026}") String webhookSecret) {
        this.txRepo = txRepo;
        this.webhookRepo = webhookRepo;
        this.ledgerRepo = ledgerRepo;
        this.subscriptionRepo = subscriptionRepo;
        this.planRepo = planRepo;
        this.bookingRepo = bookingRepo;
        this.propertyRepo = propertyRepo;
        this.maintenanceRepo = maintenanceRepo;
        this.agreementService = agreementService;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    @Transactional
    public PaymentTransaction createBookingCheckout(AuthenticatedUser user, UUID bookingId, String idempotencyKey) {
        String key = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : "BOOKING-" + bookingId;

        var existing = txRepo.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return existing.get();
        }

        Booking booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        if (!booking.getTenantId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the booking tenant can initiate checkout.");
        }
        if (booking.getStatus() != BookingStatus.PAYMENT_PENDING_HOLD) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE",
                    "Booking must be in PAYMENT_PENDING_HOLD before payment.");
        }

        String providerRef = "PSP-ZA-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        String hostedCheckoutUrl = "https://checkout.paystack.com/roamhome/" + providerRef;

        PaymentTransaction tx = new PaymentTransaction(
                UUID.randomUUID(),
                key,
                "SA_PSP_HOSTED",
                providerRef,
                user.id(),
                bookingId,
                null,
                "ACCOMMODATION",
                booking.getTotalDueCents(),
                booking.getCurrency(),
                "INTENT",
                hostedCheckoutUrl
        );
        return txRepo.save(tx);
    }

    /**
     * Processes signed PSP webhooks with strict HMAC-SHA512 signature validation
     * and unique providerEventId idempotency so retries never double-book or double-post ledger entries.
     */
    @Transactional
    public Map<String, Object> processSignedWebhook(String rawPayload, String signatureHeader) {
        if (!verifyHmacSha512(rawPayload, signatureHeader)) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_WEBHOOK_SIGNATURE",
                    "PSP webhook signature verification failed.");
        }

        JsonNode json;
        try {
            json = objectMapper.readTree(rawPayload);
        } catch (Exception e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_JSON", "Malformed JSON payload.");
        }

        String eventId = json.path("eventId").asText("");
        String eventType = json.path("eventType").asText("");
        String providerRef = json.path("providerReference").asText("");

        if (eventId.isBlank() || providerRef.isBlank()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "MISSING_WEBHOOK_FIELDS",
                    "eventId and providerReference are required.");
        }

        if (webhookRepo.existsByProviderEventId(eventId)) {
            return Map.of("status", "DUPLICATE_IGNORED", "eventId", eventId);
        }

        webhookRepo.save(new PspWebhookEvent(UUID.randomUUID(), eventId, eventType, true, rawPayload));

        PaymentTransaction tx = txRepo.findByProviderReference(providerRef)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND",
                        "Payment transaction not found for reference: " + providerRef));

        if ("charge.success".equalsIgnoreCase(eventType) && !"CAPTURED".equals(tx.getStatus())) {
            tx.updateStatus("CAPTURED");
            txRepo.save(tx);

            if ("ACCOMMODATION".equals(tx.getPaymentType()) && tx.getBookingId() != null) {
                Booking booking = bookingRepo.findById(tx.getBookingId()).orElseThrow();
                postAccommodationLedger(tx, booking);
                if (booking.getStatus() == BookingStatus.PAYMENT_PENDING_HOLD) {
                    booking.transitionTo(BookingStatus.CONFIRMED, null, null);
                    bookingRepo.save(booking);
                    propertyRepo.findById(booking.getPropertyId())
                            .ifPresent(prop -> agreementService.issueAgreement(booking, prop, "INITIAL"));
                }
            } else if ("MEMBERSHIP".equals(tx.getPaymentType())) {
                postMembershipLedger(tx);
            }

            auditService.record(tx.getPayerUserId(), "psp-webhook", "SYSTEM_PSP",
                    "PAYMENT_CAPTURED", "PaymentTransaction", tx.getId().toString(),
                    "{\"providerRef\":\"" + providerRef + "\",\"amountCents\":" + tx.getAmountCents() + "}");

            notificationService.dispatch(
                    tx.getPayerUserId(),
                    "PAYMENT_CAPTURED",
                    "Payment receipt confirmed (" + providerRef + ")",
                    "Your " + tx.getPaymentType().toLowerCase() + " payment of " + tx.getCurrency() + " "
                            + String.format("%.2f", tx.getAmountCents() / 100.0) + " was captured via SA PSP."
            );
        } else if ("charge.failed".equalsIgnoreCase(eventType)) {
            tx.updateStatus("FAILED");
            txRepo.save(tx);
        }

        return Map.of("status", "PROCESSED", "eventId", eventId, "transactionStatus", tx.getStatus());
    }

    @Transactional
    public Subscription subscribe(AuthenticatedUser user, String planCode) {
        MembershipPlan plan = planRepo.findByActiveTrueOrderByMonthlyPriceCentsAsc()
                .stream()
                .filter(p -> p.getCode().equalsIgnoreCase(planCode))
                .findFirst()
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PLAN_NOT_FOUND",
                        "Membership plan not found: " + planCode));

        // Cancel any previous active subscription for this audience
        subscriptionRepo.findByUserIdOrderByCreatedAtDesc(user.id()).stream()
                .filter(s -> "ACTIVE".equals(s.getStatus()) && s.getAudience().equals(plan.getAudience()))
                .forEach(s -> {
                    s.cancel();
                    subscriptionRepo.save(s);
                });

        Instant now = Instant.now();
        String providerRef = "SUB-ZA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Subscription sub = new Subscription(
                UUID.randomUUID(),
                user.id(),
                plan.getCode(),
                plan.getAudience(),
                plan.getMonthlyPriceCents(),
                plan.getCurrency(),
                providerRef,
                now,
                now.plus(30, ChronoUnit.DAYS)
        );
        subscriptionRepo.save(sub);

        if (plan.getMonthlyPriceCents() > 0) {
            PaymentTransaction tx = new PaymentTransaction(
                    UUID.randomUUID(),
                    "SUB-" + sub.getId(),
                    "SA_PSP_SUBSCRIPTION",
                    providerRef,
                    user.id(),
                    null,
                    sub.getId(),
                    "MEMBERSHIP",
                    plan.getMonthlyPriceCents(),
                    plan.getCurrency(),
                    "CAPTURED",
                    null
            );
            txRepo.save(tx);
            postMembershipLedger(tx);
        }

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "SUBSCRIPTION_ACTIVATED", "Subscription", sub.getId().toString(),
                "{\"planCode\":\"" + plan.getCode() + "\",\"monthlyPriceCents\":" + plan.getMonthlyPriceCents() + "}");

        notificationService.dispatch(
                user.id(),
                "SUBSCRIPTION_ACTIVATED",
                "RoamHome " + plan.getName() + " membership activated",
                "Your " + plan.getAudience().toLowerCase() + " membership (" + plan.getCode()
                        + ") is active and billed separately from accommodation rent."
        );

        return sub;
    }

    @Transactional
    public Subscription cancelSubscription(AuthenticatedUser user, UUID subscriptionId) {
        Subscription sub = subscriptionRepo.findById(subscriptionId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SUBSCRIPTION_NOT_FOUND",
                        "Subscription not found."));
        if (!sub.getUserId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised.");
        }
        sub.cancel();
        subscriptionRepo.save(sub);
        auditService.record(user.id(), user.email(), user.roles().toString(),
                "SUBSCRIPTION_CANCELLED", "Subscription", sub.getId().toString(), "{}");
        notificationService.dispatch(
                user.id(),
                "SUBSCRIPTION_CANCELLED",
                "RoamHome membership cancelled (" + sub.getPlanCode() + ")",
                "Your subscription cancellation has been recorded."
        );
        return sub;
    }

    @Transactional
    public PaymentTransaction refundTransaction(AuthenticatedUser actor, UUID transactionId, String reason) {
        PaymentTransaction tx = txRepo.findById(transactionId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND",
                        "Payment transaction not found."));
        if (!"CAPTURED".equalsIgnoreCase(tx.getStatus())) {
            throw new DomainException(HttpStatus.CONFLICT, "INVALID_PAYMENT_STATE",
                    "Only CAPTURED transactions can be refunded (current: " + tx.getStatus() + ").");
        }

        tx.updateStatus("REFUNDED");
        txRepo.save(tx);

        // Post exact balanced double-entry mirror reversal rows for every original ledger entry of this transaction
        List<LedgerEntry> originalEntries = ledgerRepo.findByTransactionIdOrderByCreatedAtAsc(tx.getId());
        if (!originalEntries.isEmpty()) {
            List<LedgerEntry> reversals = originalEntries.stream()
                    .map(orig -> new LedgerEntry(
                            UUID.randomUUID(),
                            tx.getId(),
                            orig.getAccountCode(),
                            "DEBIT".equalsIgnoreCase(orig.getEntryType()) ? "CREDIT" : "DEBIT",
                            orig.getAmountCents(),
                            orig.getCurrency(),
                            orig.getReferenceId(),
                            "Refund reversal: " + orig.getMemo()
                    ))
                    .toList();
            ledgerRepo.saveAll(reversals);
        } else {
            String ref = tx.getBookingId() != null ? tx.getBookingId().toString() : tx.getId().toString();
            ledgerRepo.saveAll(List.of(
                    new LedgerEntry(UUID.randomUUID(), tx.getId(), "LANDLORD_PAYABLE", "DEBIT",
                            tx.getAmountCents(), tx.getCurrency(), ref, "Refund reversal"),
                    new LedgerEntry(UUID.randomUUID(), tx.getId(), "PSP_CLEARING", "CREDIT",
                            tx.getAmountCents(), tx.getCurrency(), ref, "PSP refund payout")
            ));
        }

        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "PAYMENT_REFUNDED", "PaymentTransaction", tx.getId().toString(),
                "{\"amountCents\":" + tx.getAmountCents() + ",\"reason\":\"" + (reason != null ? reason.replace("\"", "'") : "") + "\"}");

        notificationService.dispatch(
                tx.getPayerUserId(),
                "PAYMENT_REFUNDED",
                "Refund processed (" + tx.getProviderReference() + ")",
                "A refund of " + tx.getCurrency() + " " + String.format("%.2f", tx.getAmountCents() / 100.0)
                        + " has been issued via SA PSP."
        );
        return tx;
    }

    public Map<String, Object> landlordEarnings(UUID landlordId) {
        List<Property> props = propertyRepo.findByLandlordIdOrderByCreatedAtDesc(landlordId);
        List<UUID> propertyIds = props.stream().map(Property::getId).toList();
        if (propertyIds.isEmpty()) {
            return Map.of("grossAccommodationCents", 0L, "platformFeesCents", 0L,
                    "cleaningCents", 0L, "netPayableCents", 0L, "confirmedBookingsCount", 0,
                    "averageStayDays", 0.0, "bookingConversionPct", 0.0,
                    "occupancyRatePct", 0.0, "rentalTargetAttainmentPct", 0.0,
                    "maintenanceSpendCents", 0L);
        }
        List<Booking> allBookings = bookingRepo.findByPropertyIdInOrderByCreatedAtDesc(propertyIds);
        List<Booking> paidBookings = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED
                        || b.getStatus() == BookingStatus.CHECKED_IN
                        || b.getStatus() == BookingStatus.COMPLETED)
                .toList();

        long gross = paidBookings.stream().mapToLong(Booking::getAccommodationAmountCents).sum();
        long fees = paidBookings.stream().mapToLong(Booking::getPlatformFeeCents).sum();
        long cleaning = paidBookings.stream().mapToLong(Booking::getCleaningFeeCents).sum();
        double avgStay = paidBookings.stream().mapToInt(Booking::getStayDays).average().orElse(0.0);
        double conversionPct = allBookings.isEmpty() ? 0.0 : (paidBookings.size() * 100.0) / allBookings.size();
        long totalBookedDays = paidBookings.stream().mapToLong(Booking::getStayDays).sum();
        double occupancyPct = Math.min(100.0, (totalBookedDays * 100.0) / Math.max(1L, props.size() * 90L));

        long monthlyTargetsSum = props.stream()
                .mapToLong(p -> p.getMonthlyTargetCents() != null ? p.getMonthlyTargetCents() : p.getRate14DayCents() * 2)
                .sum();
        double targetAttainmentPct = monthlyTargetsSum <= 0 ? 0.0 : Math.min(100.0, (gross * 100.0) / monthlyTargetsSum);

        long maintenanceSpend = maintenanceRepo.findByPropertyIdInOrderByCreatedAtDesc(propertyIds).stream()
                .mapToLong(m -> m.getFinalCostCents() != null ? m.getFinalCostCents() : 0L)
                .sum();

        return Map.ofEntries(
                Map.entry("grossAccommodationCents", gross),
                Map.entry("platformFeesCents", fees),
                Map.entry("cleaningCents", cleaning),
                Map.entry("netPayableCents", gross + cleaning),
                Map.entry("confirmedBookingsCount", paidBookings.size()),
                Map.entry("averageStayDays", Math.round(avgStay * 10.0) / 10.0),
                Map.entry("bookingConversionPct", Math.round(conversionPct * 10.0) / 10.0),
                Map.entry("occupancyRatePct", Math.round(occupancyPct * 10.0) / 10.0),
                Map.entry("rentalTargetAttainmentPct", Math.round(targetAttainmentPct * 10.0) / 10.0),
                Map.entry("maintenanceSpendCents", maintenanceSpend),
                Map.entry("payoutSchedule", "Configurable via SA PSP (no RoamHome customer wallet held)")
        );
    }

    public String computeHmacSha512(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA512 unavailable", e);
        }
    }

    private boolean verifyHmacSha512(String payload, String header) {
        if (header == null || header.isBlank()) return false;
        String computed = computeHmacSha512(payload);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                header.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Posts balanced double-entry ledger entries for accommodation capture:
     * DEBIT  PSP_CLEARING           = totalDueCents
     * CREDIT LANDLORD_PAYABLE       = accommodationAmountCents + cleaningFeeCents
     * CREDIT PLATFORM_FEE_REVENUE   = platformFeeCents
     */
    private void postAccommodationLedger(PaymentTransaction tx, Booking booking) {
        long landlordCredit = booking.getAccommodationAmountCents() + booking.getCleaningFeeCents();
        long platformCredit = booking.getPlatformFeeCents();
        String ref = booking.getId().toString();

        ledgerRepo.saveAll(List.of(
                new LedgerEntry(UUID.randomUUID(), tx.getId(), "PSP_CLEARING", "DEBIT",
                        tx.getAmountCents(), tx.getCurrency(), ref, "Hosted PSP accommodation capture"),
                new LedgerEntry(UUID.randomUUID(), tx.getId(), "LANDLORD_PAYABLE", "CREDIT",
                        landlordCredit, tx.getCurrency(), ref, "Landlord accommodation + cleaning payable"),
                new LedgerEntry(UUID.randomUUID(), tx.getId(), "PLATFORM_FEE_REVENUE", "CREDIT",
                        platformCredit, tx.getCurrency(), ref, "RoamHome platform fee revenue")
        ));
    }

    /**
     * Posts balanced double-entry ledger entries for membership billing (strictly separate from rent).
     */
    private void postMembershipLedger(PaymentTransaction tx) {
        String ref = tx.getSubscriptionId() != null ? tx.getSubscriptionId().toString() : tx.getId().toString();
        ledgerRepo.saveAll(List.of(
                new LedgerEntry(UUID.randomUUID(), tx.getId(), "PSP_CLEARING", "DEBIT",
                        tx.getAmountCents(), tx.getCurrency(), ref, "Membership subscription charge"),
                new LedgerEntry(UUID.randomUUID(), tx.getId(), "SUBSCRIPTION_REVENUE", "CREDIT",
                        tx.getAmountCents(), tx.getCurrency(), ref, "RoamHome membership revenue (separate from rent)")
        ));
    }
}
