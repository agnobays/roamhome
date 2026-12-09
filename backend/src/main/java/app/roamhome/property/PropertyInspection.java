package app.roamhome.property;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "property_inspections")
public class PropertyInspection {

    @Id
    private UUID id;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "inspection_level", nullable = false, length = 30)
    private String inspectionLevel; // LEVEL1_DIGITAL or LEVEL2_PHYSICAL

    @Column(name = "inspector_id", nullable = false)
    private UUID inspectorId;

    @Column(name = "inspected_at", nullable = false)
    private Instant inspectedAt;

    @Column(name = "checklist_json", nullable = false, columnDefinition = "TEXT")
    private String checklistJson;

    @Column(name = "evidence_document_ids_json", nullable = false, columnDefinition = "TEXT")
    private String evidenceDocumentIdsJson = "[]";

    @Column(nullable = false, length = 20)
    private String outcome; // PASSED, FAILED, CONDITIONAL

    @Column(columnDefinition = "TEXT")
    private String limitations;

    @Column(name = "reinspection_due_at")
    private Instant reinspectionDueAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PropertyInspection() {}

    public PropertyInspection(UUID id, UUID propertyId, String inspectionLevel, UUID inspectorId,
                              String checklistJson, String evidenceDocumentIdsJson,
                              String outcome, String limitations, Instant reinspectionDueAt) {
        this.id = id;
        this.propertyId = propertyId;
        this.inspectionLevel = inspectionLevel;
        this.inspectorId = inspectorId;
        this.inspectedAt = Instant.now();
        this.checklistJson = checklistJson;
        this.evidenceDocumentIdsJson = evidenceDocumentIdsJson != null ? evidenceDocumentIdsJson : "[]";
        this.outcome = outcome;
        this.limitations = limitations;
        this.reinspectionDueAt = reinspectionDueAt;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPropertyId() { return propertyId; }
    public String getInspectionLevel() { return inspectionLevel; }
    public UUID getInspectorId() { return inspectorId; }
    public Instant getInspectedAt() { return inspectedAt; }
    public String getChecklistJson() { return checklistJson; }
    public String getEvidenceDocumentIdsJson() { return evidenceDocumentIdsJson; }
    public String getOutcome() { return outcome; }
    public String getLimitations() { return limitations; }
    public Instant getReinspectionDueAt() { return reinspectionDueAt; }
}
