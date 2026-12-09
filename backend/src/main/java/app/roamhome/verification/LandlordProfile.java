package app.roamhome.verification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "landlord_profiles")
public class LandlordProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "entity_type", nullable = false, length = 30)
    private String entityType = "INDIVIDUAL"; // INDIVIDUAL, COMPANY, PROPERTY_MANAGER

    @Column(name = "legal_entity_name", length = 200)
    private String legalEntityName;

    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Column(name = "authority_status", nullable = false, length = 32)
    private String authorityStatus = "UNVERIFIED"; // UNVERIFIED, PENDING, VERIFIED, REJECTED

    @Column(name = "payout_account_status", nullable = false, length = 32)
    private String payoutAccountStatus = "UNVERIFIED"; // UNVERIFIED, PENDING_PSP, VERIFIED

    @Column(name = "payout_provider_ref", length = 120)
    private String payoutProviderRef;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LandlordProfile() {}

    public LandlordProfile(UUID userId, String entityType, String legalEntityName, String registrationNumber) {
        this.userId = userId;
        this.entityType = entityType != null ? entityType : "INDIVIDUAL";
        this.legalEntityName = legalEntityName;
        this.registrationNumber = registrationNumber;
        this.authorityStatus = "PENDING";
        this.payoutAccountStatus = "PENDING_PSP";
        this.updatedAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public String getEntityType() { return entityType; }
    public String getLegalEntityName() { return legalEntityName; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getAuthorityStatus() { return authorityStatus; }
    public String getPayoutAccountStatus() { return payoutAccountStatus; }
    public String getPayoutProviderRef() { return payoutProviderRef; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateSubmission(String entityType, String legalEntityName, String registrationNumber) {
        this.entityType = entityType != null ? entityType : this.entityType;
        this.legalEntityName = legalEntityName;
        this.registrationNumber = registrationNumber;
        this.authorityStatus = "PENDING";
        this.updatedAt = Instant.now();
    }

    public void setAuthorityStatus(String authorityStatus) {
        this.authorityStatus = authorityStatus;
        this.updatedAt = Instant.now();
    }

    public void setPayoutVerified(String providerRef) {
        this.payoutAccountStatus = "VERIFIED";
        this.payoutProviderRef = providerRef;
        this.updatedAt = Instant.now();
    }
}
