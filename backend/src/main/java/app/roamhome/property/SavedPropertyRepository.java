package app.roamhome.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SavedPropertyRepository extends JpaRepository<SavedProperty, SavedProperty.Id> {
    List<SavedProperty> findByIdUserIdOrderByCreatedAtDesc(UUID userId);
}
