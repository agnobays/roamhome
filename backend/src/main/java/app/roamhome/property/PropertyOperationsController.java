package app.roamhome.property;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserRole;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/properties")
public class PropertyOperationsController {

    private final PropertyRepository propertyRepo;
    private final PropertyAvailabilityBlockRepository blockRepo;
    private final PropertyInspectionRepository inspectionRepo;
    private final SavedPropertyRepository savedRepo;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public PropertyOperationsController(PropertyRepository propertyRepo,
                                        PropertyAvailabilityBlockRepository blockRepo,
                                        PropertyInspectionRepository inspectionRepo,
                                        SavedPropertyRepository savedRepo,
                                        AuditService auditService,
                                        ObjectMapper objectMapper) {
        this.propertyRepo = propertyRepo;
        this.blockRepo = blockRepo;
        this.inspectionRepo = inspectionRepo;
        this.savedRepo = savedRepo;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record CreateBlockRequest(
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            String reason
    ) {}

    public record RecordInspectionRequest(
            @NotBlank String inspectionLevel, // LEVEL1_DIGITAL or LEVEL2_PHYSICAL
            @NotNull Map<String, Object> checklist,
            List<UUID> evidenceDocumentIds,
            @NotBlank String outcome, // PASSED, FAILED, CONDITIONAL
            String limitations,
            Integer reinspectionDays
    ) {}

    // --- Availability Calendar Blocks ---

    @GetMapping("/{propertyId}/availability-blocks")
    public List<PropertyAvailabilityBlock> listBlocks(@PathVariable UUID propertyId) {
        return blockRepo.findByPropertyIdOrderByStartDateAsc(propertyId);
    }

    @PostMapping("/{propertyId}/availability-blocks")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public PropertyAvailabilityBlock createBlock(@PathVariable UUID propertyId,
                                                 @AuthenticationPrincipal AuthenticatedUser user,
                                                 @Valid @RequestBody CreateBlockRequest req) {
        Property property = propertyRepo.findById(propertyId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        if (!user.hasRole(UserRole.ADMIN) && !property.getLandlordId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_PROPERTY_LANDLORD", "Not authorised.");
        }
        if (!req.endDate().isAfter(req.startDate())) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_BLOCK_DATES",
                    "Block end date must be after start date.");
        }

        PropertyAvailabilityBlock block = new PropertyAvailabilityBlock(
                UUID.randomUUID(), propertyId, req.startDate(), req.endDate(), req.reason(), user.id()
        );
        return blockRepo.save(block);
    }

    @DeleteMapping("/{propertyId}/availability-blocks/{blockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public void deleteBlock(@PathVariable UUID propertyId,
                            @PathVariable UUID blockId,
                            @AuthenticationPrincipal AuthenticatedUser user) {
        Property property = propertyRepo.findById(propertyId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        if (!user.hasRole(UserRole.ADMIN) && !property.getLandlordId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_PROPERTY_LANDLORD", "Not authorised.");
        }
        blockRepo.deleteById(blockId);
    }

    // --- Level 1 Digital & Level 2 Physical Safety Inspections ---

    @GetMapping("/{propertyId}/inspections")
    public List<PropertyInspection> listInspections(@PathVariable UUID propertyId) {
        return inspectionRepo.findByPropertyIdOrderByInspectedAtDesc(propertyId);
    }

    @PostMapping("/{propertyId}/inspections")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('VERIFICATION_REVIEWER','ADMIN')")
    public PropertyInspection recordInspection(@PathVariable UUID propertyId,
                                               @AuthenticationPrincipal AuthenticatedUser inspector,
                                               @Valid @RequestBody RecordInspectionRequest req) {
        Property property = propertyRepo.findById(propertyId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));

        String level = req.inspectionLevel().trim().toUpperCase();
        String outcome = req.outcome().trim().toUpperCase();
        Instant reinspectionDue = Instant.now().plus(
                req.reinspectionDays() != null ? req.reinspectionDays() : 365, ChronoUnit.DAYS);

        PropertyInspection inspection = new PropertyInspection(
                UUID.randomUUID(),
                propertyId,
                level,
                inspector.id(),
                toJson(req.checklist()),
                toJson(req.evidenceDocumentIds() != null ? req.evidenceDocumentIds() : List.of()),
                outcome,
                req.limitations(),
                reinspectionDue
        );
        inspectionRepo.save(inspection);

        // Enforce PRD Section 7: Never grant Physical Safety badge from digital checks alone!
        if ("PASSED".equals(outcome)) {
            if ("LEVEL1_DIGITAL".equals(level)) {
                property.approveLevel1DigitalVerification(true);
            } else if ("LEVEL2_PHYSICAL".equals(level)) {
                property.recordLevel2PhysicalSafetyPass(inspection.getInspectedAt(), reinspectionDue);
            }
            propertyRepo.save(property);
        }

        auditService.record(inspector.id(), inspector.email(), inspector.roles().toString(),
                "PROPERTY_INSPECTION_" + level + "_" + outcome, "Property", propertyId.toString(),
                "{\"inspectionId\":\"" + inspection.getId() + "\"}");

        return inspection;
    }

    // --- Saved / Favourite Listings ---

    @GetMapping("/favorites/mine")
    public List<UUID> myFavorites(@AuthenticationPrincipal AuthenticatedUser user) {
        return savedRepo.findByIdUserIdOrderByCreatedAtDesc(user.id())
                .stream().map(s -> s.getId().getPropertyId()).toList();
    }

    @PostMapping("/{propertyId}/favorite")
    public Map<String, Object> toggleFavorite(@PathVariable UUID propertyId,
                                              @AuthenticationPrincipal AuthenticatedUser user) {
        SavedProperty.Id id = new SavedProperty.Id(user.id(), propertyId);
        if (savedRepo.existsById(id)) {
            savedRepo.deleteById(id);
            return Map.of("propertyId", propertyId, "saved", false);
        }
        savedRepo.save(new SavedProperty(user.id(), propertyId));
        return Map.of("propertyId", propertyId, "saved", true);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }
}
