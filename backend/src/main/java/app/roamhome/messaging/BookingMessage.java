package app.roamhome.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking_messages")
public class BookingMessage {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "sender_id", nullable = false)
    private UUID senderId;

    @Column(name = "sender_name", nullable = false, length = 200)
    private String senderName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected BookingMessage() {}

    public BookingMessage(UUID id, UUID bookingId, UUID propertyId, UUID senderId, String senderName, String body) {
        this.id = id;
        this.bookingId = bookingId;
        this.propertyId = propertyId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.body = body;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getPropertyId() { return propertyId; }
    public UUID getSenderId() { return senderId; }
    public String getSenderName() { return senderName; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
