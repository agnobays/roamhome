package app.roamhome.safety;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SafetyCaseRepository extends JpaRepository<SafetyCase, UUID> {
    List<SafetyCase> findByReporterIdOrderByCreatedAtDesc(UUID reporterId);
    List<SafetyCase> findAllByOrderByCreatedAtDesc();
    List<SafetyCase> findByStatusOrderByCreatedAtDesc(String status);
    long countByStatus(String status);
    long countBySeverityAndStatusNotIn(String severity, Collection<String> closedStatuses);
}
