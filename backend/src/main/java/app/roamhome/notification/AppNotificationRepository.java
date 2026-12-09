package app.roamhome.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AppNotificationRepository extends JpaRepository<AppNotification, UUID> {
    List<AppNotification> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<AppNotification> findByUserIdAndChannelOrderByCreatedAtDesc(UUID userId, String channel);
    long countByUserIdAndChannelAndDeliveryStatusNot(UUID userId, String channel, String deliveryStatus);
}
