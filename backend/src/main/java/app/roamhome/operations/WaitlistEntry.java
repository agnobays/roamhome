package app.roamhome.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "waitlist_entries")
public class WaitlistEntry {

    @Id
    private UUID id;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "desired_check_in", nullable = false)
    private LocalDate desiredCheckIn;

    @Column(name = "desired_duration_days", nullable = false)
    private int desiredDurationDays;

    @Column(nullable = false)
    private int occupancy = 1;

    @Column(name = "contact_preference", nullable = false, length = 30)
    private String contactPreference = "EMAIL";

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WaitlistEntry() {}

    public WaitlistEntry(UUID id, UUID propertyId, UUID userId, LocalDate desiredCheckIn,
                         int desiredDurationDays, int occupancy, String contactPreference) {
        this.id = id;
        this.propertyId = propertyId;
        this.userId = userId;
        this.desiredCheckIn = desiredCheckIn;
        this.desiredDurationDays = desiredDurationDays;
        this.occupancy = occupancy;
        this.contactPreference = contactPreference != null ? contactPreference : "EMAIL";
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPropertyId() { return propertyId; }
    public UUID getUserId() { return userId; }
    public LocalDate getDesiredCheckIn() { return desiredCheckIn; }
    public int getDesiredDurationDays() { return desiredDurationDays; }
    public int getOccupancy() { return occupancy; }
    public String getContactPreference() { return contactPreference; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void leave() { this.status = "LEFT"; }
}
