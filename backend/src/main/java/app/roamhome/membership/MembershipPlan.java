package app.roamhome.membership;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "membership_plans")
public class MembershipPlan {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 20)
    private String audience; // TENANT or LANDLORD

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "monthly_price_cents", nullable = false)
    private long monthlyPriceCents;

    @Column(nullable = false, length = 3)
    private String currency = "ZAR";

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "features_json", nullable = false, columnDefinition = "TEXT")
    private String featuresJson;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "indicative_pricing", nullable = false)
    private boolean indicativePricing = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MembershipPlan() {}

    public MembershipPlan(UUID id, String code, String audience, String name,
                          long monthlyPriceCents, String currency, String description,
                          String featuresJson, boolean active, boolean indicativePricing) {
        this.id = id;
        this.code = code;
        this.audience = audience;
        this.name = name;
        this.monthlyPriceCents = monthlyPriceCents;
        this.currency = currency;
        this.description = description;
        this.featuresJson = featuresJson;
        this.active = active;
        this.indicativePricing = indicativePricing;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getAudience() { return audience; }
    public String getName() { return name; }
    public long getMonthlyPriceCents() { return monthlyPriceCents; }
    public String getCurrency() { return currency; }
    public String getDescription() { return description; }
    public String getFeaturesJson() { return featuresJson; }
    public boolean isActive() { return active; }
    public boolean isIndicativePricing() { return indicativePricing; }
}
