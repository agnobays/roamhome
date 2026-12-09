package app.roamhome.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "trust_passport_corrections")
public class TrustPassportCorrection {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "field_reference", nullable = false, length = 120)
    private String fieldReference;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(nullable = false, length = 24)
    private String status = "OPEN";

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TrustPassportCorrection() {}

    public TrustPassportCorrection(UUID id, UUID tenantId, String fieldReference, String reason) {
        this.id = id;
        this.tenantId = tenantId;
        this.fieldReference = fieldReference;
        this.reason = reason;
        this.status = "OPEN";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getFieldReference() { return fieldReference; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public String getResolutionNote() { return resolutionNote; }
    public Instant getCreatedAt() { return createdAt; }

    public void resolve(String newStatus, String resolutionNote) {
        this.status = newStatus != null ? newStatus.trim().toUpperCase() : "RESOLVED";
        this.resolutionNote = resolutionNote;
    }
}
