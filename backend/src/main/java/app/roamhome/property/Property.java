package app.roamhome.property;

import app.roamhome.pricing.PricingMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "properties")
public class Property {

    @Id
    private UUID id;

    @Column(name = "landlord_id", nullable = false)
    private UUID landlordId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "property_type", nullable = false, length = 60)
    private String propertyType;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String suburb;

    @Column(name = "full_address", nullable = false, length = 300)
    private String fullAddress;

    @Column(nullable = false, length = 64)
    private String timezone = "Africa/Johannesburg";

    private Double latitude;
    private Double longitude;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    private int bedrooms;
    private int bathrooms;

    @Column(name = "max_occupancy", nullable = false)
    private int maxOccupancy;

    private boolean furnished = true;

    @Column(name = "amenities_json", nullable = false, columnDefinition = "TEXT")
    private String amenitiesJson = "[]";

    @Column(name = "house_rules", columnDefinition = "TEXT")
    private String houseRules;

    @Column(name = "photos_json", nullable = false, columnDefinition = "TEXT")
    private String photosJson = "[]";

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_mode", nullable = false, length = 40)
    private PricingMode pricingMode = PricingMode.HYBRID_14_DAY_BASE;

    @Column(name = "rate_14_day_cents", nullable = false)
    private long rate14DayCents;

    @Column(name = "extra_day_rate_cents")
    private Long extraDayRateCents;

    @Column(name = "per_night_rate_cents")
    private Long perNightRateCents;

    @Column(name = "monthly_target_cents")
    private Long monthlyTargetCents;

    @Column(name = "cleaning_fee_cents", nullable = false)
    private long cleaningFeeCents;

    @Column(name = "min_stay_days", nullable = false)
    private int minStayDays = 14;

    @Column(name = "max_stay_days")
    private Integer maxStayDays;

    // Two-sided & two-level verification flags (PRD Section 7)
    @Column(name = "landlord_verified", nullable = false)
    private boolean landlordVerified;

    /** Level 1: Digital listing verification (address, authority evidence, photos, amenities). */
    @Column(name = "property_details_verified", nullable = false)
    private boolean propertyDetailsVerified;

    /** Level 2: Physical safety inspection completed and passed. Never set by digital checks alone. */
    @Column(name = "property_safety_checked", nullable = false)
    private boolean propertySafetyChecked;

    @Column(name = "last_physical_inspection_at")
    private Instant lastPhysicalInspectionAt;

    @Column(name = "reinspection_due_at")
    private Instant reinspectionDueAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "listing_status", nullable = false, length = 32)
    private ListingStatus listingStatus = ListingStatus.PENDING_APPROVAL;

    @Column(name = "instant_book_enabled", nullable = false)
    private boolean instantBookEnabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Property() {}

    public Property(UUID id, UUID landlordId, String title, String propertyType,
                    String city, String suburb, String fullAddress, String description,
                    int bedrooms, int bathrooms, int maxOccupancy, boolean furnished,
                    String amenitiesJson, String houseRules, String photosJson,
                    PricingMode pricingMode, long rate14DayCents, Long extraDayRateCents,
                    Long perNightRateCents, Long monthlyTargetCents, long cleaningFeeCents,
                    Integer maxStayDays) {
        this.id = id;
        this.landlordId = landlordId;
        this.title = title;
        this.propertyType = propertyType;
        this.city = city;
        this.suburb = suburb;
        this.fullAddress = fullAddress;
        this.description = description;
        this.bedrooms = bedrooms;
        this.bathrooms = bathrooms;
        this.maxOccupancy = maxOccupancy;
        this.furnished = furnished;
        this.amenitiesJson = amenitiesJson;
        this.houseRules = houseRules;
        this.photosJson = photosJson;
        this.pricingMode = pricingMode != null ? pricingMode : PricingMode.HYBRID_14_DAY_BASE;
        this.rate14DayCents = rate14DayCents;
        this.extraDayRateCents = extraDayRateCents;
        this.perNightRateCents = perNightRateCents;
        this.monthlyTargetCents = monthlyTargetCents;
        this.cleaningFeeCents = cleaningFeeCents;
        this.minStayDays = 14;
        this.maxStayDays = maxStayDays;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getLandlordId() { return landlordId; }
    public String getTitle() { return title; }
    public String getPropertyType() { return propertyType; }
    public String getCity() { return city; }
    public String getSuburb() { return suburb; }
    public String getFullAddress() { return fullAddress; }
    public String getTimezone() { return timezone; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getDescription() { return description; }
    public int getBedrooms() { return bedrooms; }
    public int getBathrooms() { return bathrooms; }
    public int getMaxOccupancy() { return maxOccupancy; }
    public boolean isFurnished() { return furnished; }
    public String getAmenitiesJson() { return amenitiesJson; }
    public String getHouseRules() { return houseRules; }
    public String getPhotosJson() { return photosJson; }
    public PricingMode getPricingMode() { return pricingMode; }
    public long getRate14DayCents() { return rate14DayCents; }
    public Long getExtraDayRateCents() { return extraDayRateCents; }
    public Long getPerNightRateCents() { return perNightRateCents; }
    public Long getMonthlyTargetCents() { return monthlyTargetCents; }
    public long getCleaningFeeCents() { return cleaningFeeCents; }
    public int getMinStayDays() { return minStayDays; }
    public Integer getMaxStayDays() { return maxStayDays; }
    public boolean isLandlordVerified() { return landlordVerified; }
    public boolean isPropertyDetailsVerified() { return propertyDetailsVerified; }
    public boolean isPropertySafetyChecked() { return propertySafetyChecked; }
    public Instant getLastPhysicalInspectionAt() { return lastPhysicalInspectionAt; }
    public Instant getReinspectionDueAt() { return reinspectionDueAt; }
    public ListingStatus getListingStatus() { return listingStatus; }
    public boolean isInstantBookEnabled() { return instantBookEnabled; }

    public void setCoordinates(Double latitude, Double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void approveLevel1DigitalVerification(boolean landlordVerified) {
        this.landlordVerified = landlordVerified;
        this.propertyDetailsVerified = true;
        this.listingStatus = ListingStatus.ACTIVE;
        this.updatedAt = Instant.now();
    }

    public void recordLevel2PhysicalSafetyPass(Instant inspectedAt, Instant reinspectionDueAt) {
        this.propertySafetyChecked = true;
        this.lastPhysicalInspectionAt = inspectedAt;
        this.reinspectionDueAt = reinspectionDueAt;
        this.updatedAt = Instant.now();
    }

    public void setListingStatus(ListingStatus listingStatus) {
        this.listingStatus = listingStatus;
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String title, String description, String amenitiesJson, String houseRules,
                              PricingMode pricingMode, Long rate14DayCents, Long extraDayRateCents,
                              Long perNightRateCents, Long monthlyTargetCents, Long cleaningFeeCents,
                              Integer maxStayDays) {
        if (title != null && !title.isBlank()) this.title = title.trim();
        if (description != null && !description.isBlank()) this.description = description.trim();
        if (amenitiesJson != null) this.amenitiesJson = amenitiesJson;
        if (houseRules != null) this.houseRules = houseRules;
        if (pricingMode != null) this.pricingMode = pricingMode;
        if (rate14DayCents != null && rate14DayCents >= 10000) this.rate14DayCents = rate14DayCents;
        if (extraDayRateCents != null) this.extraDayRateCents = extraDayRateCents;
        if (perNightRateCents != null) this.perNightRateCents = perNightRateCents;
        if (monthlyTargetCents != null) this.monthlyTargetCents = monthlyTargetCents;
        if (cleaningFeeCents != null && cleaningFeeCents >= 0) this.cleaningFeeCents = cleaningFeeCents;
        if (maxStayDays != null) this.maxStayDays = maxStayDays;
        this.updatedAt = Instant.now();
    }
}
