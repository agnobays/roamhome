package app.roamhome.verification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "contact_verifications")
public class ContactVerification {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 20)
    private String channel; // EMAIL or MOBILE

    @Column(nullable = false, length = 255)
    private String destination;

    @Column(name = "otp_hash", nullable = false, length = 64)
    private String otpHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ContactVerification() {}

    public ContactVerification(UUID id, UUID userId, String channel, String destination,
                               String otpHash, Instant expiresAt) {
        this.id = id;
        this.userId = userId;
        this.channel = channel;
        this.destination = destination;
        this.otpHash = otpHash;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getChannel() { return channel; }
    public String getDestination() { return destination; }
    public String getOtpHash() { return otpHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public int getAttempts() { return attempts; }
    public Instant getVerifiedAt() { return verifiedAt; }

    public void incrementAttempts() { this.attempts++; }
    public void markVerified() { this.verifiedAt = Instant.now(); }
}
