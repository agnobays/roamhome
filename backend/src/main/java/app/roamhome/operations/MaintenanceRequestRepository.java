package app.roamhome.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MaintenanceRequestRepository extends JpaRepository<MaintenanceRequest, UUID> {
    List<MaintenanceRequest> findByRequesterIdOrderByCreatedAtDesc(UUID requesterId);
    List<MaintenanceRequest> findByPropertyIdInOrderByCreatedAtDesc(Collection<UUID> propertyIds);
    long countByStatusIn(Collection<String> statuses);
}
