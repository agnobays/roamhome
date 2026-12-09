package app.roamhome.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    List<Booking> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<Booking> findByPropertyIdInOrderByCreatedAtDesc(Collection<UUID> propertyIds);

    @Query("""
        SELECT COUNT(b) > 0 FROM Booking b
        WHERE b.propertyId = :propertyId
          AND b.status IN :activeStatuses
          AND b.checkInDate < :checkOutDate
          AND b.checkOutDate > :checkInDate
          AND (:excludeBookingId IS NULL OR b.id <> :excludeBookingId)
    """)
    boolean existsOverlappingBooking(
            @Param("propertyId") UUID propertyId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
            @Param("excludeBookingId") UUID excludeBookingId
    );
}
