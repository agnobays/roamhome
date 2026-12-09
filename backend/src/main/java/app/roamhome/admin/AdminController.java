package app.roamhome.admin;

import app.roamhome.common.AuditEvent;
import app.roamhome.common.AuditEventRepository;
import app.roamhome.common.RoamHomeProperties;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AuditEventRepository auditRepository;
    private final RoamHomeProperties properties;

    public AdminController(AuditEventRepository auditRepository, RoamHomeProperties properties) {
        this.auditRepository = auditRepository;
        this.properties = properties;
    }

    @GetMapping("/audit-events")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditEvent> recentAuditEvents() {
        return auditRepository.findTop100ByOrderByCreatedAtDesc();
    }

    @GetMapping("/config")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> platformConfig() {
        return Map.of(
                "minimumStayDays", properties.booking().minimumStayDays(),
                "defaultHoldHours", properties.booking().defaultHoldHours(),
                "defaultTimezone", properties.booking().defaultTimezone(),
                "defaultPlatformFeeBps", properties.pricing().defaultPlatformFeeBps(),
                "currency", properties.pricing().currency(),
                "customerWalletEnabled", properties.compliance().customerWalletEnabled(),
                "depositsEnabled", properties.compliance().depositsEnabled()
        );
    }
}
