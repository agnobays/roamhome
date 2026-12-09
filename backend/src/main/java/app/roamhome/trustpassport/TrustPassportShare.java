package app.roamhome.trustpassport;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "trust_passport_shares")
public class TrustPassportShare {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "landlord_id", nullable = false)
    private UUID landlordId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(nullable = false, length = 120)
    private String purpose;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected TrustPassportShare() {}

    public TrustPassportShare(UUID id, UUID tenantId, UUID landlordId, UUID bookingId, String purpose) {
        this.id = id;
        this.tenantId = tenantId;
        this.landlordId = landlordId;
        this.bookingId = bookingId;
        this.purpose = purpose;
        this.grantedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getLandlordId() { return landlordId; }
    public UUID getBookingId() { return bookingId; }
    public String getPurpose() { return purpose; }
    public Instant getGrantedAt() { return grantedAt; }
    public Instant getRevokedAt() { return revokedAt; }

    public void revoke() {
        this.revokedAt = Instant.now();
    }
}
