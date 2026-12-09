package app.roamhome.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "maintenance_requests")
public class MaintenanceRequest {

    @Id
    private UUID id;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 20)
    private String urgency = "MEDIUM";

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "preferred_access_times", length = 200)
    private String preferredAccessTimes;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "contractor_name", length = 150)
    private String contractorName;

    @Column(name = "estimated_cost_cents")
    private Long estimatedCostCents;

    @Column(name = "final_cost_cents")
    private Long finalCostCents;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MaintenanceRequest() {}

    public MaintenanceRequest(UUID id, UUID propertyId, UUID bookingId, UUID requesterId,
                              String category, String urgency, String description,
                              String preferredAccessTimes) {
        this.id = id;
        this.propertyId = propertyId;
        this.bookingId = bookingId;
        this.requesterId = requesterId;
        this.category = category;
        this.urgency = urgency != null ? urgency : "MEDIUM";
        this.description = description;
        this.preferredAccessTimes = preferredAccessTimes;
        this.status = "OPEN";
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPropertyId() { return propertyId; }
    public UUID getBookingId() { return bookingId; }
    public UUID getRequesterId() { return requesterId; }
    public String getCategory() { return category; }
    public String getUrgency() { return urgency; }
    public String getDescription() { return description; }
    public String getPreferredAccessTimes() { return preferredAccessTimes; }
    public String getStatus() { return status; }
    public String getContractorName() { return contractorName; }
    public Long getEstimatedCostCents() { return estimatedCostCents; }
    public Long getFinalCostCents() { return finalCostCents; }
    public String getResolutionNote() { return resolutionNote; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateProgress(String status, String contractorName, Long estimatedCostCents,
                               Long finalCostCents, String resolutionNote) {
        if (status != null && !status.isBlank()) this.status = status.toUpperCase();
        if (contractorName != null) this.contractorName = contractorName;
        if (estimatedCostCents != null) this.estimatedCostCents = estimatedCostCents;
        if (finalCostCents != null) this.finalCostCents = finalCostCents;
        if (resolutionNote != null) this.resolutionNote = resolutionNote;
        this.updatedAt = Instant.now();
    }
}
