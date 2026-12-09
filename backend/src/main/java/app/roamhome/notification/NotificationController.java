package app.roamhome.notification;

import app.roamhome.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    public record NotificationInboxResponse(
            long unreadCount,
            List<AppNotification> notifications
    ) {}

    public record UpdatePreferencesRequest(
            boolean emailEnabled,
            boolean smsEnabled,
            boolean whatsappEnabled,
            boolean pushEnabled
    ) {}

    @GetMapping("/mine")
    public NotificationInboxResponse myNotifications(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "IN_APP") String channel) {
        return new NotificationInboxResponse(
                notificationService.unreadCount(user.id()),
                notificationService.listForUser(user.id(), channel)
        );
    }

    @PostMapping("/{id}/read")
    public AppNotification markRead(@PathVariable UUID id,
                                    @AuthenticationPrincipal AuthenticatedUser user) {
        return notificationService.markRead(user.id(), id);
    }

    @PostMapping("/read-all")
    public Map<String, Object> markAllRead(@AuthenticationPrincipal AuthenticatedUser user) {
        int updated = notificationService.markAllRead(user.id());
        return Map.of("markedReadCount", updated, "unreadCount", 0);
    }

    @GetMapping("/preferences")
    public NotificationPreference getPreferences(@AuthenticationPrincipal AuthenticatedUser user) {
        return notificationService.getPreferences(user.id());
    }

    @PutMapping("/preferences")
    public NotificationPreference updatePreferences(@AuthenticationPrincipal AuthenticatedUser user,
                                                    @RequestBody UpdatePreferencesRequest req) {
        return notificationService.updatePreferences(
                user.id(),
                req.emailEnabled(),
                req.smsEnabled(),
                req.whatsappEnabled(),
                req.pushEnabled()
        );
    }
}
