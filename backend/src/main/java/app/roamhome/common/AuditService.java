package app.roamhome.common;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuditService {

    private static final String GENESIS_HASH = "0".repeat(64);
    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AuditEvent record(UUID actorId, String actorEmail, String actorRoles,
                             String action, String entityType, String entityId, String detailsJson) {
        String prevHash = repository.findTopByOrderByCreatedAtDesc()
                .map(AuditEvent::getEventHash)
                .orElse(GENESIS_HASH);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        String payload = String.join("|",
                prevHash, id.toString(), String.valueOf(actorId),
                action, entityType, entityId, String.valueOf(detailsJson), now.toString());
        String hash = sha256(payload);
        AuditEvent event = new AuditEvent(
                id, actorId, actorEmail, actorRoles,
                action, entityType, entityId, detailsJson, prevHash, hash, now
        );
        return repository.save(event);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
