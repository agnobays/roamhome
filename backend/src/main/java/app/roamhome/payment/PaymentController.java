package app.roamhome.payment;

import app.roamhome.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentLedgerService paymentService;
    private final PaymentTransactionRepository txRepo;
    private final LedgerEntryRepository ledgerRepo;
    private final SubscriptionRepository subscriptionRepo;

    public PaymentController(PaymentLedgerService paymentService,
                             PaymentTransactionRepository txRepo,
                             LedgerEntryRepository ledgerRepo,
                             SubscriptionRepository subscriptionRepo) {
        this.paymentService = paymentService;
        this.txRepo = txRepo;
        this.ledgerRepo = ledgerRepo;
        this.subscriptionRepo = subscriptionRepo;
    }

    public record SubscribeRequest(@NotBlank String planCode) {}
    public record RefundRequest(String reason) {}

    @PostMapping("/payments/{transactionId}/refund")
    @PreAuthorize("hasAnyRole('ADMIN','LANDLORD')")
    public PaymentTransaction refund(@PathVariable UUID transactionId,
                                     @AuthenticationPrincipal AuthenticatedUser actor,
                                     @RequestBody(required = false) RefundRequest req) {
        return paymentService.refundTransaction(actor, transactionId, req != null ? req.reason() : null);
    }

    @PostMapping("/payments/bookings/{bookingId}/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public PaymentTransaction createBookingCheckout(
            @PathVariable UUID bookingId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return paymentService.createBookingCheckout(user, bookingId, idempotencyKey);
    }

    @PostMapping("/payments/webhooks/psp")
    public Map<String, Object> handlePspWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-RoamHome-Signature", required = false) String signature) {
        return paymentService.processSignedWebhook(rawPayload, signature);
    }

    @GetMapping("/payments/statements/mine")
    public List<PaymentTransaction> myTransactions(@AuthenticationPrincipal AuthenticatedUser user) {
        return txRepo.findByPayerUserIdOrderByCreatedAtDesc(user.id());
    }

    @GetMapping("/payments/{transactionId}/ledger")
    @PreAuthorize("hasRole('ADMIN')")
    public List<LedgerEntry> ledgerForTransaction(@PathVariable UUID transactionId) {
        return ledgerRepo.findByTransactionIdOrderByCreatedAtAsc(transactionId);
    }

    @GetMapping("/payments/landlord/earnings")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public Map<String, Object> landlordEarnings(@AuthenticationPrincipal AuthenticatedUser user) {
        return paymentService.landlordEarnings(user.id());
    }

    @PostMapping("/subscriptions/subscribe")
    @ResponseStatus(HttpStatus.CREATED)
    public Subscription subscribe(@AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody SubscribeRequest req) {
        return paymentService.subscribe(user, req.planCode());
    }

    @PostMapping("/subscriptions/{id}/cancel")
    public Subscription cancelSubscription(@PathVariable UUID id,
                                           @AuthenticationPrincipal AuthenticatedUser user) {
        return paymentService.cancelSubscription(user, id);
    }

    @GetMapping("/subscriptions/mine")
    public List<Subscription> mySubscriptions(@AuthenticationPrincipal AuthenticatedUser user) {
        return subscriptionRepo.findByUserIdOrderByCreatedAtDesc(user.id());
    }
}
