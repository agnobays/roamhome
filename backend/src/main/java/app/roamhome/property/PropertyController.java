package app.roamhome.property;

import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserRole;
import app.roamhome.notification.NotificationService;
import app.roamhome.pricing.PricingMode;
import app.roamhome.security.AuthenticatedUser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/properties")
public class PropertyController {

    private static final Set<BookingStatus> BLOCKING_STATUSES = EnumSet.of(
            BookingStatus.PAYMENT_PENDING_HOLD,
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN
    );

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final PropertyAvailabilityBlockRepository blockRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public PropertyController(PropertyRepository propertyRepository,
                              BookingRepository bookingRepository,
                              PropertyAvailabilityBlockRepository blockRepository,
                              AuditService auditService,
                              NotificationService notificationService,
                              ObjectMapper objectMapper) {
        this.propertyRepository = propertyRepository;
        this.bookingRepository = bookingRepository;
        this.blockRepository = blockRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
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

    public record UpdatePropertyRequest(
            String title,
            String description,
            List<String> amenities,
            String houseRules,
            PricingMode pricingMode,
            Long rate14DayCents,
            Long extraDayRateCents,
            Long perNightRateCents,
            Long monthlyTargetCents,
            Long cleaningFeeCents,
            Integer maxStayDays
    ) {}

    public record UpdateListingStatusRequest(@NotBlank String status, String reason) {}

    @GetMapping
    public List<PropertySummaryDto> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String propertyType,
            @RequestParam(required = false) Integer minBedrooms,
            @RequestParam(required = false) Integer minBathrooms,
            @RequestParam(required = false) Boolean furnished,
            @RequestParam(required = false) String amenity,
            @RequestParam(required = false) Long min14DayCents,
            @RequestParam(required = false) Long max14DayCents,
            @RequestParam(required = false) Boolean safetyCheckedOnly,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut
    ) {
        return propertyRepository.findByListingStatusOrderByCreatedAtDesc(ListingStatus.ACTIVE)
                .stream()
                .filter(p -> city == null || city.isBlank() || p.getCity().equalsIgnoreCase(city.trim()))
                .filter(p -> propertyType == null || propertyType.isBlank()
                        || p.getPropertyType().equalsIgnoreCase(propertyType.trim()))
                .filter(p -> query == null || query.isBlank()
                        || p.getTitle().toLowerCase().contains(query.toLowerCase())
                        || p.getSuburb().toLowerCase().contains(query.toLowerCase())
                        || p.getCity().toLowerCase().contains(query.toLowerCase())
                        || p.getDescription().toLowerCase().contains(query.toLowerCase()))
                .filter(p -> minBedrooms == null || p.getBedrooms() >= minBedrooms)
                .filter(p -> minBathrooms == null || p.getBathrooms() >= minBathrooms)
                .filter(p -> furnished == null || p.isFurnished() == furnished)
                .filter(p -> amenity == null || amenity.isBlank()
                        || p.getAmenitiesJson().toLowerCase().contains(amenity.trim().toLowerCase()))
                .filter(p -> min14DayCents == null || p.getRate14DayCents() >= min14DayCents)
                .filter(p -> max14DayCents == null || p.getRate14DayCents() <= max14DayCents)
                .filter(p -> safetyCheckedOnly == null || !safetyCheckedOnly || p.isPropertySafetyChecked())
                .filter(p -> {
                    if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
                        return true;
                    }
                    return !bookingRepository.existsOverlappingBooking(p.getId(), checkIn, checkOut, BLOCKING_STATUSES, null)
                            && !blockRepository.existsOverlappingBlock(p.getId(), checkIn, checkOut);
                })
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

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public PropertySummaryDto update(@PathVariable UUID id,
                                     @AuthenticationPrincipal AuthenticatedUser user,
                                     @RequestBody UpdatePropertyRequest req) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        if (!user.hasRole(UserRole.ADMIN) && !property.getLandlordId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_PROPERTY_LANDLORD", "Not authorised to edit this property.");
        }
        property.updateDetails(
                req.title(),
                req.description(),
                req.amenities() != null ? writeJson(req.amenities()) : null,
                req.houseRules(),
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
                "PROPERTY_UPDATED", "Property", property.getId().toString(), "{}");
        return toDto(property);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public PropertySummaryDto updateStatus(@PathVariable UUID id,
                                           @AuthenticationPrincipal AuthenticatedUser user,
                                           @Valid @RequestBody UpdateListingStatusRequest req) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        boolean isAdmin = user.hasRole(UserRole.ADMIN);
        if (!isAdmin && !property.getLandlordId().equals(user.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_PROPERTY_LANDLORD", "Not authorised.");
        }

        ListingStatus target;
        try {
            target = ListingStatus.valueOf(req.status().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_LISTING_STATUS", "Invalid status: " + req.status());
        }

        if (!isAdmin && target == ListingStatus.ACTIVE && !property.isPropertyDetailsVerified()) {
            throw new DomainException(HttpStatus.CONFLICT, "VERIFICATION_REQUIRED",
                    "Listing must pass Level 1 Digital verification before activation.");
        }
        if (!isAdmin && target == ListingStatus.SUSPENDED) {
            throw new DomainException(HttpStatus.FORBIDDEN, "ADMIN_ONLY", "Only administrators can suspend listings.");
        }

        property.setListingStatus(target);
        propertyRepository.save(property);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "PROPERTY_STATUS_" + target.name(), "Property", property.getId().toString(),
                "{\"reason\":\"" + (req.reason() != null ? req.reason().replace("\"", "'") : "") + "\"}");

        notificationService.dispatch(
                property.getLandlordId(),
                "PROPERTY_STATUS_CHANGED",
                "Listing status updated: " + property.getTitle() + " (" + target.name() + ")",
                req.reason() != null && !req.reason().isBlank()
                        ? req.reason()
                        : "Your listing status is now " + target.name() + "."
        );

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

        notificationService.dispatch(
                property.getLandlordId(),
                "PROPERTY_VERIFIED_LEVEL1",
                "Level 1 Digital Verification passed: " + property.getTitle(),
                "Your listing now displays Property Details Verified and is ACTIVE for 14+ day bookings."
        );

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

        notificationService.dispatch(
                property.getLandlordId(),
                "PROPERTY_VERIFIED_LEVEL2",
                "Level 2 Physical Safety Checked passed: " + property.getTitle(),
                "Your listing now displays the Property Safety Checked badge following on-site physical inspection."
        );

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
