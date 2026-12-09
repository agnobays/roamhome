package app.roamhome.property;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.pricing.PricingMode;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/properties")
public class PropertyController {

    private final PropertyRepository propertyRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public PropertyController(PropertyRepository propertyRepository,
                              AuditService auditService,
                              ObjectMapper objectMapper) {
        this.propertyRepository = propertyRepository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record VerificationBadgeDto(String code, String label, String explanation) {}

    public record PropertySummaryDto(
            UUID id,
            UUID landlordId,
            String title,
            String propertyType,
            String city,
            String suburb,
            String timezone,
            String description,
            int bedrooms,
            int bathrooms,
            int maxOccupancy,
            boolean furnished,
            List<String> amenities,
            String houseRules,
            List<String> photos,
            PricingMode pricingMode,
            long rate14DayCents,
            Long extraDayRateCents,
            Long monthlyTargetCents,
            long cleaningFeeCents,
            int minStayDays,
            Integer maxStayDays,
            ListingStatus listingStatus,
            boolean landlordVerified,
            boolean propertyDetailsVerified,
            boolean propertySafetyChecked,
            Instant lastPhysicalInspectionAt,
            List<VerificationBadgeDto> badges
    ) {}

    public record CreatePropertyRequest(
            @NotBlank String title,
            @NotBlank String propertyType,
            @NotBlank String city,
            @NotBlank String suburb,
            @NotBlank String fullAddress,
            @NotBlank String description,
            @Min(0) int bedrooms,
            @Min(1) int bathrooms,
            @Min(1) int maxOccupancy,
            boolean furnished,
            List<String> amenities,
            String houseRules,
            List<String> photos,
            PricingMode pricingMode,
            @Min(10000) long rate14DayCents,
            Long extraDayRateCents,
            Long perNightRateCents,
            Long monthlyTargetCents,
            @Min(0) long cleaningFeeCents,
            Integer maxStayDays
    ) {}

    @GetMapping
    public List<PropertySummaryDto> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer minBedrooms,
            @RequestParam(required = false) Long max14DayCents,
            @RequestParam(required = false) Boolean safetyCheckedOnly
    ) {
        return propertyRepository.findByListingStatusOrderByCreatedAtDesc(ListingStatus.ACTIVE)
                .stream()
                .filter(p -> city == null || city.isBlank() || p.getCity().equalsIgnoreCase(city.trim()))
                .filter(p -> query == null || query.isBlank()
                        || p.getTitle().toLowerCase().contains(query.toLowerCase())
                        || p.getSuburb().toLowerCase().contains(query.toLowerCase())
                        || p.getCity().toLowerCase().contains(query.toLowerCase()))
                .filter(p -> minBedrooms == null || p.getBedrooms() >= minBedrooms)
                .filter(p -> max14DayCents == null || p.getRate14DayCents() <= max14DayCents)
                .filter(p -> safetyCheckedOnly == null || !safetyCheckedOnly || p.isPropertySafetyChecked())
                .map(this::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    public PropertySummaryDto getById(@PathVariable UUID id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND",
                        "Property not found."));
        return toDto(property);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public List<PropertySummaryDto> myProperties(@AuthenticationPrincipal AuthenticatedUser user) {
        return propertyRepository.findByLandlordIdOrderByCreatedAtDesc(user.id())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @GetMapping("/review-list")
    @PreAuthorize("hasAnyRole('VERIFICATION_REVIEWER','ADMIN')")
    public List<PropertySummaryDto> propertiesForReview() {
        return propertyRepository.findAll()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public PropertySummaryDto create(@AuthenticationPrincipal AuthenticatedUser user,
                                     @Valid @RequestBody CreatePropertyRequest req) {
        Property property = new Property(
                UUID.randomUUID(),
                user.id(),
                req.title(),
                req.propertyType(),
                req.city(),
                req.suburb(),
                req.fullAddress(),
                req.description(),
                req.bedrooms(),
                req.bathrooms(),
                req.maxOccupancy(),
                req.furnished(),
                writeJson(req.amenities() != null ? req.amenities() : List.of()),
                req.houseRules(),
                writeJson(req.photos() != null ? req.photos() : List.of()),
                req.pricingMode(),
                req.rate14DayCents(),
                req.extraDayRateCents(),
                req.perNightRateCents(),
                req.monthlyTargetCents(),
                req.cleaningFeeCents(),
                req.maxStayDays()
        );
        propertyRepository.save(property);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "PROPERTY_CREATED", "Property", property.getId().toString(),
                "{\"city\":\"" + property.getCity() + "\",\"status\":\"PENDING_APPROVAL\"}");

        return toDto(property);
    }

    @PostMapping("/{id}/verify/level1")
    @PreAuthorize("hasAnyRole('VERIFICATION_REVIEWER','ADMIN')")
    public PropertySummaryDto verifyLevel1(@PathVariable UUID id,
                                           @AuthenticationPrincipal AuthenticatedUser reviewer) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        property.approveLevel1DigitalVerification(true);
        propertyRepository.save(property);

        auditService.record(reviewer.id(), reviewer.email(), reviewer.roles().toString(),
                "PROPERTY_LEVEL1_VERIFIED", "Property", property.getId().toString(),
                "{\"badge\":\"PROPERTY_DETAILS_VERIFIED\"}");

        return toDto(property);
    }

    @PostMapping("/{id}/verify/level2-physical")
    @PreAuthorize("hasAnyRole('VERIFICATION_REVIEWER','ADMIN')")
    public PropertySummaryDto verifyLevel2Physical(@PathVariable UUID id,
                                                   @AuthenticationPrincipal AuthenticatedUser reviewer) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        Instant now = Instant.now();
        property.recordLevel2PhysicalSafetyPass(now, now.plus(365, ChronoUnit.DAYS));
        propertyRepository.save(property);

        auditService.record(reviewer.id(), reviewer.email(), reviewer.roles().toString(),
                "PROPERTY_LEVEL2_PHYSICAL_INSPECTED", "Property", property.getId().toString(),
                "{\"badge\":\"PROPERTY_SAFETY_CHECKED\"}");

        return toDto(property);
    }

    private PropertySummaryDto toDto(Property p) {
        List<VerificationBadgeDto> badges = new ArrayList<>();
        if (p.isLandlordVerified()) {
            badges.add(new VerificationBadgeDto("LANDLORD_VERIFIED", "Landlord Verified",
                    "Landlord identity and legitimate authority to let/manage this property have been checked."));
        }
        if (p.isPropertyDetailsVerified()) {
            badges.add(new VerificationBadgeDto("PROPERTY_DETAILS_VERIFIED", "Property Details Verified",
                    "Level 1 digital verification completed: address, ownership/mandate evidence, photos, and amenities reviewed."));
        }
        if (p.isPropertySafetyChecked()) {
            badges.add(new VerificationBadgeDto("PROPERTY_SAFETY_CHECKED", "Property Safety Checked",
                    "Level 2 physical on-site safety inspection completed covering locks, electrical/fire safety, water/sanitation, and habitability."));
        }

        return new PropertySummaryDto(
                p.getId(),
                p.getLandlordId(),
                p.getTitle(),
                p.getPropertyType(),
                p.getCity(),
                p.getSuburb(),
                p.getTimezone(),
                p.getDescription(),
                p.getBedrooms(),
                p.getBathrooms(),
                p.getMaxOccupancy(),
                p.isFurnished(),
                readJsonList(p.getAmenitiesJson()),
                p.getHouseRules(),
                readJsonList(p.getPhotosJson()),
                p.getPricingMode(),
                p.getRate14DayCents(),
                p.getExtraDayRateCents(),
                p.getMonthlyTargetCents(),
                p.getCleaningFeeCents(),
                p.getMinStayDays(),
                p.getMaxStayDays(),
                p.getListingStatus(),
                p.isLandlordVerified(),
                p.isPropertyDetailsVerified(),
                p.isPropertySafetyChecked(),
                p.getLastPhysicalInspectionAt(),
                badges
        );
    }

    private List<String> readJsonList(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }
}
