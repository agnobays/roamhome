package app.roamhome.booking;

import app.roamhome.pricing.PricingMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    private UUID id;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    @Column(name = "stay_days", nullable = false)
    private int stayDays;

    @Column(name = "guests_count", nullable = false)
    private int guestsCount = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BookingStatus status;

    @Column(nullable = false, length = 3)
    private String currency = "ZAR";

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_mode_used", nullable = false, length = 40)
    private PricingMode pricingModeUsed;

    @Column(name = "accommodation_amount_cents", nullable = false)
    private long accommodationAmountCents;

    @Column(name = "platform_fee_cents", nullable = false)
    private long platformFeeCents;

    @Column(name = "cleaning_fee_cents", nullable = false)
    private long cleaningFeeCents;

    @Column(name = "deposit_amount_cents", nullable = false)
    private long depositAmountCents;

    @Column(name = "total_due_cents", nullable = false)
    private long totalDueCents;

    @Column(name = "price_snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String priceSnapshotJson;

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    @Column(name = "landlord_decision_note", columnDefinition = "TEXT")
    private String landlordDecisionNote;

    @Column(name = "tenant_note", columnDefinition = "TEXT")
    private String tenantNote;

    @Column(name = "proposed_check_in_date")
    private LocalDate proposedCheckInDate;

    @Column(name = "proposed_check_out_date")
    private LocalDate proposedCheckOutDate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Booking() {}

    public Booking(UUID id, UUID propertyId, UUID tenantId, LocalDate checkInDate, LocalDate checkOutDate,
                   int stayDays, int guestsCount, BookingStatus status, String currency,
                   PricingMode pricingModeUsed, long accommodationAmountCents, long platformFeeCents,
                   long cleaningFeeCents, long depositAmountCents, long totalDueCents,
                   String priceSnapshotJson, String tenantNote) {
        this.id = id;
        this.propertyId = propertyId;
        this.tenantId = tenantId;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.stayDays = stayDays;
        this.guestsCount = guestsCount;
        this.status = status;
        this.currency = currency;
        this.pricingModeUsed = pricingModeUsed;
        this.accommodationAmountCents = accommodationAmountCents;
        this.platformFeeCents = platformFeeCents;
        this.cleaningFeeCents = cleaningFeeCents;
        this.depositAmountCents = depositAmountCents;
        this.totalDueCents = totalDueCents;
        this.priceSnapshotJson = priceSnapshotJson;
        this.tenantNote = tenantNote;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPropertyId() { return propertyId; }
    public UUID getTenantId() { return tenantId; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public int getStayDays() { return stayDays; }
    public int getGuestsCount() { return guestsCount; }
    public BookingStatus getStatus() { return status; }
    public String getCurrency() { return currency; }
    public PricingMode getPricingModeUsed() { return pricingModeUsed; }
    public long getAccommodationAmountCents() { return accommodationAmountCents; }
    public long getPlatformFeeCents() { return platformFeeCents; }
    public long getCleaningFeeCents() { return cleaningFeeCents; }
    public long getDepositAmountCents() { return depositAmountCents; }
    public long getTotalDueCents() { return totalDueCents; }
    public String getPriceSnapshotJson() { return priceSnapshotJson; }
    public Instant getHoldExpiresAt() { return holdExpiresAt; }
    public String getLandlordDecisionNote() { return landlordDecisionNote; }
    public String getTenantNote() { return tenantNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void transitionTo(BookingStatus newStatus, String landlordNote, Instant holdExpiresAt) {
        this.status = newStatus;
        if (landlordNote != null) {
            this.landlordDecisionNote = landlordNote;
        }
        this.holdExpiresAt = holdExpiresAt;
        this.updatedAt = Instant.now();
    }

    public LocalDate getProposedCheckInDate() { return proposedCheckInDate; }
    public LocalDate getProposedCheckOutDate() { return proposedCheckOutDate; }

    public void proposeAlternativeDates(LocalDate proposedCheckIn, LocalDate proposedCheckOut, String note) {
        this.proposedCheckInDate = proposedCheckIn;
        this.proposedCheckOutDate = proposedCheckOut;
        this.status = BookingStatus.MORE_INFO_REQUESTED;
        if (note != null && !note.isBlank()) {
            this.landlordDecisionNote = note;
        }
        this.updatedAt = Instant.now();
    }

    public void applyApprovedExtension(LocalDate newCheckOutDate, int newStayDays,
                                       long addedAccommodationCents, long addedPlatformFeeCents) {
        this.checkOutDate = newCheckOutDate;
        this.stayDays = newStayDays;
        this.accommodationAmountCents += addedAccommodationCents;
        this.platformFeeCents += addedPlatformFeeCents;
        this.totalDueCents += (addedAccommodationCents + addedPlatformFeeCents);
        this.updatedAt = Instant.now();
    }
}
