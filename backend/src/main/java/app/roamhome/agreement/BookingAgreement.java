package app.roamhome.agreement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking_agreements")
public class BookingAgreement {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "agreement_type", nullable = false, length = 30)
    private String agreementType = "INITIAL";

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "terms_body", nullable = false, columnDefinition = "TEXT")
    private String termsBody;

    @Column(name = "tenant_accepted_at")
    private Instant tenantAcceptedAt;

    @Column(name = "landlord_accepted_at")
    private Instant landlordAcceptedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected BookingAgreement() {}

    public BookingAgreement(UUID id, UUID bookingId, String agreementType,
                            int versionNumber, String termsBody) {
        this.id = id;
        this.bookingId = bookingId;
        this.agreementType = agreementType;
        this.versionNumber = versionNumber;
        this.termsBody = termsBody;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public String getAgreementType() { return agreementType; }
    public int getVersionNumber() { return versionNumber; }
    public String getTermsBody() { return termsBody; }
    public Instant getTenantAcceptedAt() { return tenantAcceptedAt; }
    public Instant getLandlordAcceptedAt() { return landlordAcceptedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void markTenantAccepted() { this.tenantAcceptedAt = Instant.now(); }
    public void markLandlordAccepted() { this.landlordAcceptedAt = Instant.now(); }
}
