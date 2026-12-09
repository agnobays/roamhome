package app.roamhome.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookingExtensionRepository extends JpaRepository<BookingExtension, UUID> {
    List<BookingExtension> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
}
