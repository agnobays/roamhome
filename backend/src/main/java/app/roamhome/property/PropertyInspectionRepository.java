package app.roamhome.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PropertyInspectionRepository extends JpaRepository<PropertyInspection, UUID> {
    List<PropertyInspection> findByPropertyIdOrderByInspectedAtDesc(UUID propertyId);
}
