package app.roamhome.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findByPropertyIdAndModerationStatusOrderByCreatedAtDesc(UUID propertyId, String status);
    List<Review> findByRevieweeIdAndModerationStatusOrderByCreatedAtDesc(UUID revieweeId, String status);
    boolean existsByBookingIdAndReviewDirection(UUID bookingId, String direction);
}
