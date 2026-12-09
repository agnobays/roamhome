package app.roamhome.property;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface PropertyAvailabilityBlockRepository extends JpaRepository<PropertyAvailabilityBlock, UUID> {
    List<PropertyAvailabilityBlock> findByPropertyIdOrderByStartDateAsc(UUID propertyId);

    @Query("""
        SELECT COUNT(b) > 0 FROM PropertyAvailabilityBlock b
        WHERE b.propertyId = :propertyId
          AND b.startDate < :checkOutDate
          AND b.endDate > :checkInDate
    """)
    boolean existsOverlappingBlock(
            @Param("propertyId") UUID propertyId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate
    );
}
