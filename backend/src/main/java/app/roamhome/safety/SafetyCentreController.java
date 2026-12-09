package app.roamhome.safety;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.notification.NotificationService;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/safety")
public class SafetyCentreController {

    private static final Set<String> VALID_STATUSES = Set.of(
            "OPEN", "IN_REVIEW", "ESCALATED", "RESOLVED", "CLOSED", "APPEALED"
    );

    private final SafetyCaseRepository repository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public SafetyCentreController(SafetyCaseRepository repository,
                                  AuditService auditService,
                                  NotificationService notificationService,
                                  ObjectMapper objectMapper) {
        this.repository = repository;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    public record CreateCaseRequest(
            @NotBlank String category,
            String severity,
            UUID propertyId,
            UUID bookingId,
            @NotBlank String description,
            String preferredContactMethod,
            List<UUID> evidenceDocumentIds
    ) {}

    public record TriageCaseRequest(
            @NotBlank String status,
            String severity,
            UUID assignedToUserId,
            String resolutionNotes
    ) {}

    public record AppealCaseRequest(@NotBlank String reason) {}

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
        if (req.evidenceDocumentIds() != null && !req.evidenceDocumentIds().isEmpty()) {
            try {
                safetyCase.setEvidenceDocumentIdsJson(objectMapper.writeValueAsString(req.evidenceDocumentIds()));
            } catch (Exception ignored) {}
        }
        repository.save(safetyCase);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "SAFETY_CASE_OPENED", "SafetyCase", safetyCase.getCaseReference(),
                "{\"category\":\"" + req.category() + "\",\"severity\":\"" + safetyCase.getSeverity() + "\"}");

        notificationService.dispatch(
                user.id(),
                "SAFETY_CASE_OPENED",
                "Safety Centre case logged: " + safetyCase.getCaseReference(),
                "We have received your " + safetyCase.getCategory().replace('_', ' ')
                        + " report (" + safetyCase.getSeverity() + "). Support Ops will respond via "
                        + safetyCase.getPreferredContactMethod() + "."
        );

        return safetyCase;
    }

    @GetMapping("/cases/mine")
    public List<SafetyCase> myCases(@AuthenticationPrincipal AuthenticatedUser user) {
        return repository.findByReporterIdOrderByCreatedAtDesc(user.id());
    }

    @PostMapping("/cases/{id}/appeal")
    public SafetyCase appealCase(@PathVariable UUID id,
                                 @AuthenticationPrincipal AuthenticatedUser user,
                                 @Valid @RequestBody AppealCaseRequest req) {
        SafetyCase safetyCase = repository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SAFETY_CASE_NOT_FOUND",
                        "Safety case not found."));
        if (!safetyCase.getReporterId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the reporter may appeal this case.");
        }
        safetyCase.appeal(req.reason());
        repository.save(safetyCase);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "SAFETY_CASE_APPEALED", "SafetyCase", safetyCase.getCaseReference(), "{}");
        notificationService.dispatch(
                user.id(),
                "SAFETY_CASE_APPEALED",
                "Appeal logged for " + safetyCase.getCaseReference(),
                "Your appeal has been escalated to RoamHome Support Ops for senior review."
        );
        return safetyCase;
    }

    @GetMapping("/cases")
    @PreAuthorize("hasAnyRole('SUPPORT_OPS','ADMIN')")
    public List<SafetyCase> allCases(@RequestParam(required = false) String status) {
        if (status != null && !status.isBlank()) {
            return repository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase());
        }
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/cases/{id}/triage")
    @PreAuthorize("hasAnyRole('SUPPORT_OPS','ADMIN')")
    public SafetyCase triageCase(@PathVariable UUID id,
                                 @AuthenticationPrincipal AuthenticatedUser staff,
                                 @Valid @RequestBody TriageCaseRequest req) {
        String normalizedStatus = req.status().trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_SAFETY_STATUS",
                    "Status must be one of: " + VALID_STATUSES);
        }

        SafetyCase safetyCase = repository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SAFETY_CASE_NOT_FOUND",
                        "Safety case not found."));

        UUID assignee = req.assignedToUserId() != null ? req.assignedToUserId() : staff.id();
        safetyCase.triage(normalizedStatus, req.severity(), assignee, req.resolutionNotes());
        repository.save(safetyCase);

        auditService.record(staff.id(), staff.email(), staff.roles().toString(),
                "SAFETY_CASE_TRIAGED_" + normalizedStatus, "SafetyCase", safetyCase.getCaseReference(),
                "{\"status\":\"" + normalizedStatus + "\",\"severity\":\"" + safetyCase.getSeverity() + "\"}");

        String updateSummary = req.resolutionNotes() != null && !req.resolutionNotes().isBlank()
                ? "Status updated to " + normalizedStatus + ". Notes: " + req.resolutionNotes().trim()
                : "Your Safety Centre case status was updated to " + normalizedStatus + ".";
        notificationService.dispatch(
                safetyCase.getReporterId(),
                "SAFETY_CASE_UPDATED",
                "Safety case " + safetyCase.getCaseReference() + " updated (" + normalizedStatus + ")",
                updateSummary
        );

        return safetyCase;
    }
}
