package app.roamhome.notification;

import app.roamhome.common.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Multi-channel notification dispatcher supporting IN_APP inbox notifications
 * plus preference-gated EMAIL, SMS, WHATSAPP, and PUSH outbox records.
 */
@Service
public class NotificationService {

    private final AppNotificationRepository notificationRepo;
    private final NotificationPreferenceRepository preferenceRepo;

    public NotificationService(AppNotificationRepository notificationRepo,
                               NotificationPreferenceRepository preferenceRepo) {
        this.notificationRepo = notificationRepo;
        this.preferenceRepo = preferenceRepo;
    }

    @Transactional
    public AppNotification dispatch(UUID userId, String eventType, String title, String body) {
        AppNotification inApp = new AppNotification(
                UUID.randomUUID(), userId, eventType, "IN_APP", title, body
        );
        List<AppNotification> batch = new ArrayList<>();
        batch.add(inApp);

        NotificationPreference pref = preferenceRepo.findById(userId)
                .orElseGet(() -> preferenceRepo.save(new NotificationPreference(userId)));

        if (pref.isEmailEnabled()) {
            batch.add(new AppNotification(UUID.randomUUID(), userId, eventType, "EMAIL", title, body));
        }
        if (pref.isSmsEnabled()) {
            batch.add(new AppNotification(UUID.randomUUID(), userId, eventType, "SMS", title, body));
        }
        if (pref.isWhatsappEnabled()) {
            batch.add(new AppNotification(UUID.randomUUID(), userId, eventType, "WHATSAPP", title, body));
        }
        if (pref.isPushEnabled()) {
            batch.add(new AppNotification(UUID.randomUUID(), userId, eventType, "PUSH", title, body));
        }

        notificationRepo.saveAll(batch);
        return inApp;
    }

    public List<AppNotification> listForUser(UUID userId, String channel) {
        if (channel == null || channel.isBlank() || "IN_APP".equalsIgnoreCase(channel)) {
            return notificationRepo.findByUserIdAndChannelOrderByCreatedAtDesc(userId, "IN_APP");
        }
        if ("ALL".equalsIgnoreCase(channel)) {
            return notificationRepo.findByUserIdOrderByCreatedAtDesc(userId);
        }
        return notificationRepo.findByUserIdAndChannelOrderByCreatedAtDesc(userId, channel.trim().toUpperCase());
    }

    public long unreadCount(UUID userId) {
        return notificationRepo.countByUserIdAndChannelAndDeliveryStatusNot(userId, "IN_APP", "READ");
    }

    @Transactional
    public AppNotification markRead(UUID userId, UUID notificationId) {
        AppNotification notification = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Notification not found."));
        if (!notification.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised to modify this notification.");
        }
        notification.markRead();
        return notificationRepo.save(notification);
    }

    @Transactional
    public int markAllRead(UUID userId) {
        List<AppNotification> items = notificationRepo.findByUserIdAndChannelOrderByCreatedAtDesc(userId, "IN_APP");
        int updated = 0;
        for (AppNotification n : items) {
            if (!"READ".equals(n.getDeliveryStatus())) {
                n.markRead();
                updated++;
            }
        }
        if (updated > 0) {
            notificationRepo.saveAll(items);
        }
        return updated;
    }

    @Transactional
    public NotificationPreference getPreferences(UUID userId) {
        return preferenceRepo.findById(userId)
                .orElseGet(() -> preferenceRepo.save(new NotificationPreference(userId)));
    }

    @Transactional
    public NotificationPreference updatePreferences(UUID userId, boolean email, boolean sms,
                                                    boolean whatsapp, boolean push) {
        NotificationPreference pref = preferenceRepo.findById(userId)
                .orElseGet(() -> new NotificationPreference(userId));
        pref.update(email, sms, whatsapp, push);
        return preferenceRepo.save(pref);
    }
}
