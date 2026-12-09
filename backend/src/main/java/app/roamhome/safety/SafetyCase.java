package app.roamhome.safety;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "safety_cases")
public class SafetyCase {

    @Id
    private UUID id;

    @Column(name = "case_reference", nullable = false, unique = true, length = 40)
    private String caseReference;

    @Column(name = "reporter_id", nullable = false)
    private UUID reporterId;

    @Column(name = "property_id")
    private UUID propertyId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 20)
    private String severity = "MEDIUM";

    @Column(nullable = false, length = 32)
    private String status = "OPEN";

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "preferred_contact_method", nullable = false, length = 32)
    private String preferredContactMethod = "EMAIL";

    @Column(name = "evidence_document_ids_json", nullable = false, columnDefinition = "TEXT")
    private String evidenceDocumentIdsJson = "[]";

    @Column(name = "assigned_to_user_id")
    private UUID assignedToUserId;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SafetyCase() {}

    public SafetyCase(UUID id, String caseReference, UUID reporterId, UUID propertyId,
                      UUID bookingId, String category, String severity, String description,
                      String preferredContactMethod) {
        this.id = id;
        this.caseReference = caseReference;
        this.reporterId = reporterId;
        this.propertyId = propertyId;
        this.bookingId = bookingId;
        this.category = category;
        this.severity = severity != null ? severity : "MEDIUM";
        this.description = description;
        this.preferredContactMethod = preferredContactMethod != null ? preferredContactMethod : "EMAIL";
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getCaseReference() { return caseReference; }
    public UUID getReporterId() { return reporterId; }
    public UUID getPropertyId() { return propertyId; }
    public UUID getBookingId() { return bookingId; }
    public String getCategory() { return category; }
    public String getSeverity() { return severity; }
    public String getStatus() { return status; }
    public String getDescription() { return description; }
    public String getPreferredContactMethod() { return preferredContactMethod; }
    public String getEvidenceDocumentIdsJson() { return evidenceDocumentIdsJson; }
    public UUID getAssignedToUserId() { return assignedToUserId; }
    public String getResolutionNotes() { return resolutionNotes; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void triage(String newStatus, String newSeverity, UUID assignedToUserId, String resolutionNotes) {
        if (newStatus != null && !newStatus.isBlank()) {
            this.status = newStatus.trim().toUpperCase();
        }
        if (newSeverity != null && !newSeverity.isBlank()) {
            this.severity = newSeverity.trim().toUpperCase();
        }
        if (assignedToUserId != null) {
            this.assignedToUserId = assignedToUserId;
        }
        if (resolutionNotes != null && !resolutionNotes.isBlank()) {
            this.resolutionNotes = resolutionNotes.trim();
        }
        if ("RESOLVED".equals(this.status) || "CLOSED".equals(this.status)) {
            if (this.resolvedAt == null) {
                this.resolvedAt = Instant.now();
            }
        }
        this.updatedAt = Instant.now();
    }

    public void setEvidenceDocumentIdsJson(String evidenceDocumentIdsJson) {
        this.evidenceDocumentIdsJson = evidenceDocumentIdsJson != null ? evidenceDocumentIdsJson : "[]";
    }

    public void appeal(String appealReason) {
        this.status = "APPEALED";
        String existing = this.resolutionNotes != null ? this.resolutionNotes + "\n" : "";
        this.resolutionNotes = existing + "[APPEAL] " + appealReason.trim();
        this.updatedAt = Instant.now();
    }
}
