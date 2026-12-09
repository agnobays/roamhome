package app.roamhome.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "plan_code", nullable = false, length = 64)
    private String planCode;

    @Column(nullable = false, length = 20)
    private String audience;

    @Column(name = "monthly_price_cents", nullable = false)
    private long monthlyPriceCents;

    @Column(nullable = false, length = 3)
    private String currency = "ZAR";

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE";

    @Column(name = "provider_subscription_ref", length = 120)
    private String providerSubscriptionRef;

    @Column(name = "current_period_start", nullable = false)
    private Instant currentPeriodStart;

    @Column(name = "current_period_end", nullable = false)
    private Instant currentPeriodEnd;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Subscription() {}

    public Subscription(UUID id, UUID userId, String planCode, String audience,
                        long monthlyPriceCents, String currency, String providerSubscriptionRef,
                        Instant periodStart, Instant periodEnd) {
        this.id = id;
        this.userId = userId;
        this.planCode = planCode;
        this.audience = audience;
        this.monthlyPriceCents = monthlyPriceCents;
        this.currency = currency;
        this.status = "ACTIVE";
        this.providerSubscriptionRef = providerSubscriptionRef;
        this.currentPeriodStart = periodStart;
        this.currentPeriodEnd = periodEnd;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getPlanCode() { return planCode; }
    public String getAudience() { return audience; }
    public long getMonthlyPriceCents() { return monthlyPriceCents; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getProviderSubscriptionRef() { return providerSubscriptionRef; }
    public Instant getCurrentPeriodStart() { return currentPeriodStart; }
    public Instant getCurrentPeriodEnd() { return currentPeriodEnd; }
    public Instant getCancelledAt() { return cancelledAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void cancel() {
        this.status = "CANCELLED";
        this.cancelledAt = Instant.now();
    }
}
