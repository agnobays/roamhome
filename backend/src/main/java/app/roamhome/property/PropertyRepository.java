package app.roamhome.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PropertyRepository extends JpaRepository<Property, UUID> {
    List<Property> findByListingStatusOrderByCreatedAtDesc(ListingStatus status);
    List<Property> findByLandlordIdOrderByCreatedAtDesc(UUID landlordId);
}
