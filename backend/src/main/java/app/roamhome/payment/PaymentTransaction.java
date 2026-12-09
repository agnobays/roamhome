package app.roamhome.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {

    @Id
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
    private String idempotencyKey;

    @Column(name = "provider_name", nullable = false, length = 60)
    private String providerName;

    @Column(name = "provider_reference", unique = true, length = 120)
    private String providerReference;

    @Column(name = "payer_user_id", nullable = false)
    private UUID payerUserId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(name = "subscription_id")
    private UUID subscriptionId;

    @Column(name = "payment_type", nullable = false, length = 30)
    private String paymentType; // ACCOMMODATION, MEMBERSHIP, REFUND

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Column(nullable = false, length = 3)
    private String currency = "ZAR";

    @Column(nullable = false, length = 30)
    private String status; // INTENT, AUTHORIZED, CAPTURED, FAILED, REFUNDED

    @Column(name = "checkout_url", length = 500)
    private String checkoutUrl;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PaymentTransaction() {}

    public PaymentTransaction(UUID id, String idempotencyKey, String providerName,
                              String providerReference, UUID payerUserId, UUID bookingId,
                              UUID subscriptionId, String paymentType, long amountCents,
                              String currency, String status, String checkoutUrl) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.providerName = providerName;
        this.providerReference = providerReference;
        this.payerUserId = payerUserId;
        this.bookingId = bookingId;
        this.subscriptionId = subscriptionId;
        this.paymentType = paymentType;
        this.amountCents = amountCents;
        this.currency = currency;
        this.status = status;
        this.checkoutUrl = checkoutUrl;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getProviderName() { return providerName; }
    public String getProviderReference() { return providerReference; }
    public UUID getPayerUserId() { return payerUserId; }
    public UUID getBookingId() { return bookingId; }
    public UUID getSubscriptionId() { return subscriptionId; }
    public String getPaymentType() { return paymentType; }
    public long getAmountCents() { return amountCents; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateStatus(String status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }
}
