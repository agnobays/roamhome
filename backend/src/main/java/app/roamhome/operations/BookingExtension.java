package app.roamhome.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "booking_extensions")
public class BookingExtension {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "requested_new_checkout", nullable = false)
    private LocalDate requestedNewCheckout;

    @Column(name = "extra_days", nullable = false)
    private int extraDays;

    @Column(name = "added_accommodation_cents", nullable = false)
    private long addedAccommodationCents;

    @Column(name = "added_platform_fee_cents", nullable = false)
    private long addedPlatformFeeCents;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "landlord_note", columnDefinition = "TEXT")
    private String landlordNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected BookingExtension() {}

    public BookingExtension(UUID id, UUID bookingId, LocalDate requestedNewCheckout, int extraDays,
                            long addedAccommodationCents, long addedPlatformFeeCents) {
        this.id = id;
        this.bookingId = bookingId;
        this.requestedNewCheckout = requestedNewCheckout;
        this.extraDays = extraDays;
        this.addedAccommodationCents = addedAccommodationCents;
        this.addedPlatformFeeCents = addedPlatformFeeCents;
        this.status = "PENDING";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public LocalDate getRequestedNewCheckout() { return requestedNewCheckout; }
    public int getExtraDays() { return extraDays; }
    public long getAddedAccommodationCents() { return addedAccommodationCents; }
    public long getAddedPlatformFeeCents() { return addedPlatformFeeCents; }
    public String getStatus() { return status; }
    public String getLandlordNote() { return landlordNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }

    public void decide(String newStatus, String note) {
        this.status = newStatus;
        this.landlordNote = note;
        this.decidedAt = Instant.now();
    }
}
