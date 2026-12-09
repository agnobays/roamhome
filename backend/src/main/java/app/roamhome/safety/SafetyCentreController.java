package app.roamhome.safety;

import app.roamhome.common.AuditService;
import app.roamhome.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/safety")
public class SafetyCentreController {

    private final SafetyCaseRepository repository;
    private final AuditService auditService;

    public SafetyCentreController(SafetyCaseRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    public record CreateCaseRequest(
            @NotBlank String category,
            String severity,
            UUID propertyId,
            UUID bookingId,
            @NotBlank String description,
            String preferredContactMethod
    ) {}

    @GetMapping("/emergency-contacts")
    public Map<String, Object> emergencyContacts() {
        return Map.of(
                "market", "South Africa",
                "disclaimer", "RoamHome Support is NOT an emergency response service. If you are in immediate danger, contact local South African emergency services immediately.",
                "contacts", List.of(
                        Map.of("service", "South African Police Service (SAPS)", "number", "10111"),
                        Map.of("service", "Ambulance & Fire Emergency", "number", "10177"),
                        Map.of("service", "Mobile Emergency (All SA Networks)", "number", "112"),
                        Map.of("service", "GBV Command Centre (24/7)", "number", "0800 428 428")
                )
        );
    }

    @PostMapping("/cases")
    @ResponseStatus(HttpStatus.CREATED)
    public SafetyCase reportCase(@AuthenticationPrincipal AuthenticatedUser user,
                                 @Valid @RequestBody CreateCaseRequest req) {
        String ref = "RH-SAFE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        SafetyCase safetyCase = new SafetyCase(
                UUID.randomUUID(),
                ref,
                user.id(),
                req.propertyId(),
                req.bookingId(),
                req.category(),
                req.severity(),
                req.description(),
                req.preferredContactMethod()
        );
        repository.save(safetyCase);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "SAFETY_CASE_OPENED", "SafetyCase", safetyCase.getCaseReference(),
                "{\"category\":\"" + req.category() + "\"}");

        return safetyCase;
    }

    @GetMapping("/cases/mine")
    public List<SafetyCase> myCases(@AuthenticationPrincipal AuthenticatedUser user) {
        return repository.findByReporterIdOrderByCreatedAtDesc(user.id());
    }
}
