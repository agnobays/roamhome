package app.roamhome.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "condition_reports")
public class ConditionReport {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "report_type", nullable = false, length = 20)
    private String reportType; // CHECK_IN or CHECK_OUT

    @Column(name = "rooms_json", nullable = false, columnDefinition = "TEXT")
    private String roomsJson;

    /** Damage allegations recorded separately from confirmed findings (PRD Section 10). */
    @Column(name = "damage_allegations_json", nullable = false, columnDefinition = "TEXT")
    private String damageAllegationsJson = "[]";

    @Column(name = "confirmed_findings_json", nullable = false, columnDefinition = "TEXT")
    private String confirmedFindingsJson = "[]";

    @Column(name = "tenant_acknowledged_at")
    private Instant tenantAcknowledgedAt;

    @Column(name = "landlord_acknowledged_at")
    private Instant landlordAcknowledgedAt;

    @Column(name = "disagreement_note", columnDefinition = "TEXT")
    private String disagreementNote;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ConditionReport() {}

    public ConditionReport(UUID id, UUID bookingId, UUID propertyId, String reportType,
                           String roomsJson, String damageAllegationsJson, UUID createdBy) {
        this.id = id;
        this.bookingId = bookingId;
        this.propertyId = propertyId;
        this.reportType = reportType;
        this.roomsJson = roomsJson;
        this.damageAllegationsJson = damageAllegationsJson != null ? damageAllegationsJson : "[]";
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getPropertyId() { return propertyId; }
    public String getReportType() { return reportType; }
    public String getRoomsJson() { return roomsJson; }
    public String getDamageAllegationsJson() { return damageAllegationsJson; }
    public String getConfirmedFindingsJson() { return confirmedFindingsJson; }
    public Instant getTenantAcknowledgedAt() { return tenantAcknowledgedAt; }
    public Instant getLandlordAcknowledgedAt() { return landlordAcknowledgedAt; }
    public String getDisagreementNote() { return disagreementNote; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void acknowledge(boolean isTenant, String disagreementNote) {
        if (isTenant) this.tenantAcknowledgedAt = Instant.now();
        else this.landlordAcknowledgedAt = Instant.now();
        if (disagreementNote != null && !disagreementNote.isBlank()) {
            this.disagreementNote = disagreementNote;
        }
    }
}
