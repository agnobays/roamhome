package app.roamhome.verification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "verification_cases")
public class VerificationCase {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "case_type", nullable = false, length = 40)
    private String caseType; // TENANT_IDENTITY, LANDLORD_IDENTITY, LANDLORD_AUTHORITY, ADDITIONAL_INFO_REVIEW

    @Column(nullable = false, length = 32)
    private String status = "PENDING"; // PENDING, MORE_INFO_REQUESTED, APPROVED, REJECTED

    @Column(name = "document_type", length = 60)
    private String documentType;

    @Column(name = "provider_name", length = 60)
    private String providerName;

    @Column(name = "provider_reference", length = 120)
    private String providerReference;

    @Column(name = "liveness_status", length = 32)
    private String livenessStatus;

    @Column(name = "evidence_document_ids_json", nullable = false, columnDefinition = "TEXT")
    private String evidenceDocumentIdsJson = "[]";

    @Column(name = "submission_note", columnDefinition = "TEXT")
    private String submissionNote;

    @Column(name = "reviewer_id")
    private UUID reviewerId;

    @Column(name = "reviewer_note", columnDefinition = "TEXT")
    private String reviewerNote;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected VerificationCase() {}

    public VerificationCase(UUID id, UUID userId, String caseType, String documentType,
                            String providerName, String providerReference, String livenessStatus,
                            String evidenceDocumentIdsJson, String submissionNote) {
        this.id = id;
        this.userId = userId;
        this.caseType = caseType;
        this.documentType = documentType;
        this.providerName = providerName;
        this.providerReference = providerReference;
        this.livenessStatus = livenessStatus;
        this.evidenceDocumentIdsJson = evidenceDocumentIdsJson != null ? evidenceDocumentIdsJson : "[]";
        this.submissionNote = submissionNote;
        this.status = "PENDING";
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getCaseType() { return caseType; }
    public String getStatus() { return status; }
    public String getDocumentType() { return documentType; }
    public String getProviderName() { return providerName; }
    public String getProviderReference() { return providerReference; }
    public String getLivenessStatus() { return livenessStatus; }
    public String getEvidenceDocumentIdsJson() { return evidenceDocumentIdsJson; }
    public String getSubmissionNote() { return submissionNote; }
    public UUID getReviewerId() { return reviewerId; }
    public String getReviewerNote() { return reviewerNote; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void decide(UUID reviewerId, String newStatus, String reviewerNote) {
        this.reviewerId = reviewerId;
        this.status = newStatus;
        this.reviewerNote = reviewerNote;
        this.reviewedAt = Instant.now();
        this.updatedAt = Instant.now();
    }
}
