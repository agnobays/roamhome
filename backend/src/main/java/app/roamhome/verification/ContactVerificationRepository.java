package app.roamhome.verification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ContactVerificationRepository extends JpaRepository<ContactVerification, UUID> {
    Optional<ContactVerification> findTopByUserIdAndChannelOrderByCreatedAtDesc(UUID userId, String channel);
}
