package app.roamhome.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "psp_webhook_events")
public class PspWebhookEvent {

    @Id
    private UUID id;

    @Column(name = "provider_event_id", nullable = false, unique = true, length = 160)
    private String providerEventId;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    @Column(name = "signature_verified", nullable = false)
    private boolean signatureVerified;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected PspWebhookEvent() {}

    public PspWebhookEvent(UUID id, String providerEventId, String eventType,
                           boolean signatureVerified, String payloadJson) {
        this.id = id;
        this.providerEventId = providerEventId;
        this.eventType = eventType;
        this.signatureVerified = signatureVerified;
        this.payloadJson = payloadJson;
        this.processedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getProviderEventId() { return providerEventId; }
    public String getEventType() { return eventType; }
    public boolean isSignatureVerified() { return signatureVerified; }
    public Instant getProcessedAt() { return processedAt; }
}
