package app.roamhome.verification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface VerificationCaseRepository extends JpaRepository<VerificationCase, UUID> {
    List<VerificationCase> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<VerificationCase> findByStatusInOrderByCreatedAtAsc(Collection<String> statuses);
}
