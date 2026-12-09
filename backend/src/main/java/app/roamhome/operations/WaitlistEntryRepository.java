package app.roamhome.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, UUID> {
    List<WaitlistEntry> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<WaitlistEntry> findByPropertyIdAndStatusOrderByCreatedAtAsc(UUID propertyId, String status);
}
