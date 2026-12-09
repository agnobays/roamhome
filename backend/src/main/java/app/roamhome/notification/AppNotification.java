package app.roamhome.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_notifications")
public class AppNotification {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(nullable = false, length = 20)
    private String channel = "IN_APP";

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "delivery_status", nullable = false, length = 24)
    private String deliveryStatus = "SENT";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AppNotification() {}

    public AppNotification(UUID id, UUID userId, String eventType, String channel,
                           String title, String body) {
        this.id = id;
        this.userId = userId;
        this.eventType = eventType;
        this.channel = channel != null ? channel : "IN_APP";
        this.title = title;
        this.body = body;
        this.deliveryStatus = "SENT";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getEventType() { return eventType; }
    public String getChannel() { return channel; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public Instant getCreatedAt() { return createdAt; }

    public void markRead() { this.deliveryStatus = "READ"; }
}
