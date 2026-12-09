package app.roamhome.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_mfa_secrets")
public class UserMfaSecret {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "base32_secret", nullable = false, length = 128)
    private String base32Secret;

    @Column(nullable = false)
    private boolean confirmed;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserMfaSecret() {}

    public UserMfaSecret(UUID userId, String base32Secret) {
        this.userId = userId;
        this.base32Secret = base32Secret;
        this.createdAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public String getBase32Secret() { return base32Secret; }
    public boolean isConfirmed() { return confirmed; }
    public Instant getConfirmedAt() { return confirmedAt; }

    public void confirm() {
        this.confirmed = true;
        this.confirmedAt = Instant.now();
    }
}
