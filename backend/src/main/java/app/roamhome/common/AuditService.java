package app.roamhome.common;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuditService {

    public static final String GENESIS_HASH = "0".repeat(64);
    private final AuditEventRepository repository;

    public record ChainVerificationResult(
            boolean valid,
            int totalEvents,
            String latestHash,
            UUID firstBrokenEventId
    ) {}

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public synchronized AuditEvent record(UUID actorId, String actorEmail, String actorRoles,
                                          String action, String entityType, String entityId, String detailsJson) {
        Optional<AuditEvent> latest = repository.findTopByOrderByCreatedAtDesc();
        String prevHash = latest.map(AuditEvent::getEventHash).orElse(GENESIS_HASH);

        // Truncate to milliseconds and guarantee strict monotonic ordering across H2 & PostgreSQL
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        if (latest.isPresent() && !now.isAfter(latest.get().getCreatedAt())) {
            now = latest.get().getCreatedAt().plusMillis(1);
        }

        UUID id = UUID.randomUUID();
        String hash = computeEventHash(prevHash, id, actorId, action, entityType, entityId, detailsJson, now);
        AuditEvent event = new AuditEvent(
                id, actorId, actorEmail, actorRoles,
                action, entityType, entityId, detailsJson, prevHash, hash, now
        );
        return repository.save(event);
    }

    @Transactional(readOnly = true)
    public ChainVerificationResult verifyChain() {
        List<AuditEvent> events = repository.findAllByOrderByCreatedAtAsc();
        String expectedPrev = GENESIS_HASH;
        for (AuditEvent e : events) {
            if (!expectedPrev.equals(e.getPreviousHash())) {
                return new ChainVerificationResult(false, events.size(), expectedPrev, e.getId());
            }
            String recomputed = computeEventHash(
                    e.getPreviousHash(), e.getId(), e.getActorId(),
                    e.getAction(), e.getEntityType(), e.getEntityId(),
                    e.getDetailsJson(), e.getCreatedAt().truncatedTo(ChronoUnit.MILLIS)
            );
            if (!recomputed.equals(e.getEventHash())) {
                return new ChainVerificationResult(false, events.size(), expectedPrev, e.getId());
            }
            expectedPrev = e.getEventHash();
        }
        return new ChainVerificationResult(true, events.size(), expectedPrev, null);
    }

    private String computeEventHash(String prevHash, UUID id, UUID actorId, String action,
                                    String entityType, String entityId, String detailsJson, Instant createdAt) {
        String payload = String.join("|",
                prevHash, id.toString(), String.valueOf(actorId),
                action, entityType, entityId, String.valueOf(detailsJson), createdAt.toString());
        return sha256(payload);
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
