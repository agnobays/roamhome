package app.roamhome.common;

import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.booking.BookingStatus;
import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.identity.UserRole;
import app.roamhome.membership.MembershipPlan;
import app.roamhome.membership.MembershipPlanRepository;
import app.roamhome.notification.AppNotification;
import app.roamhome.notification.AppNotificationRepository;
import app.roamhome.operations.Review;
import app.roamhome.operations.ReviewRepository;
import app.roamhome.pricing.PricingMode;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyInspection;
import app.roamhome.property.PropertyInspectionRepository;
import app.roamhome.property.PropertyRepository;
import app.roamhome.safety.SafetyCase;
import app.roamhome.safety.SafetyCaseRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Loads authentic South African seed datasets from the repository's real {@code data/} folder
 * when running under the zero-Docker "local" profile.
 */
@Component
@Profile("local")
public class LocalSeedDataRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalSeedDataRunner.class);

    private final UserAccountRepository userRepo;
    private final MembershipPlanRepository planRepo;
    private final PropertyRepository propertyRepo;
    private final PropertyInspectionRepository inspectionRepo;
    private final BookingRepository bookingRepo;
    private final ReviewRepository reviewRepo;
    private final SafetyCaseRepository safetyCaseRepo;
    private final AppNotificationRepository notificationRepo;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final String configuredSeedDir;

    public LocalSeedDataRunner(UserAccountRepository userRepo,
                               MembershipPlanRepository planRepo,
                               PropertyRepository propertyRepo,
                               PropertyInspectionRepository inspectionRepo,
                               BookingRepository bookingRepo,
                               ReviewRepository reviewRepo,
                               SafetyCaseRepository safetyCaseRepo,
                               AppNotificationRepository notificationRepo,
                               AuditService auditService,
                               PasswordEncoder passwordEncoder,
                               ObjectMapper objectMapper,
                               @Value("${roamhome.data.seed-dir:}") String configuredSeedDir) {
        this.userRepo = userRepo;
        this.planRepo = planRepo;
        this.propertyRepo = propertyRepo;
        this.inspectionRepo = inspectionRepo;
        this.bookingRepo = bookingRepo;
        this.reviewRepo = reviewRepo;
        this.safetyCaseRepo = safetyCaseRepo;
        this.notificationRepo = notificationRepo;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.configuredSeedDir = configuredSeedDir;
    }

    @Override
    public void run(String... args) throws Exception {
        if (userRepo.count() > 0) {
            return;
        }

        Path dataDir = resolveDataDirectory();
        log.info("Loading RoamHome South Africa real dataset from: {}", dataDir.toAbsolutePath().normalize());

        int usersLoaded = seedUsers(dataDir.resolve("users.json"));
        int plansLoaded = seedMembershipPlans(dataDir.resolve("membership-plans.json"));
        int propsLoaded = seedProperties(dataDir.resolve("properties.json"));
        int inspectionsLoaded = seedInspections(dataDir.resolve("inspections.json"));
        int bookingsLoaded = seedBookings(dataDir.resolve("bookings.json"));
        int reviewsLoaded = seedReviews(dataDir.resolve("reviews.json"));
        int safetyLoaded = seedSafetyCases(dataDir.resolve("safety-cases.json"));
        int notificationsLoaded = seedNotifications(dataDir.resolve("notifications.json"));

        auditService.record(
                null,
                "system@roamhome.app",
                "[SYSTEM]",
                "REAL_DATA_SEEDED",
                "Platform",
                "roamhome-za",
                "{\"users\":" + usersLoaded + ",\"properties\":" + propsLoaded + ",\"bookings\":" + bookingsLoaded + "}"
        );

        log.info("Seeded real dataset: {} users, {} plans, {} properties, {} inspections, {} bookings, {} reviews, {} safety cases, {} notifications.",
                usersLoaded, plansLoaded, propsLoaded, inspectionsLoaded, bookingsLoaded, reviewsLoaded, safetyLoaded, notificationsLoaded);
    }

    private Path resolveDataDirectory() {
        List<Path> candidates = new ArrayList<>();
        if (configuredSeedDir != null && !configuredSeedDir.isBlank()) {
            candidates.add(Path.of(configuredSeedDir));
        }
        candidates.add(Path.of("data"));
        candidates.add(Path.of("..", "data"));
        candidates.add(Path.of("..", "..", "data"));

        for (Path candidate : candidates) {
            if (Files.isDirectory(candidate) && Files.exists(candidate.resolve("users.json"))) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not locate RoamHome real data directory (checked: " + candidates + ")");
    }

    private int seedUsers(Path file) throws IOException {
        JsonNode arr = objectMapper.readTree(file.toFile());
        String hash = passwordEncoder.encode("RoamHome2026!");
        List<UserAccount> accounts = new ArrayList<>();

        for (JsonNode n : arr) {
            Set<UserRole> roles = new HashSet<>();
            for (JsonNode r : n.path("roles")) {
                roles.add(UserRole.valueOf(r.asText()));
            }
            UserAccount acc = new UserAccount(
                    UUID.fromString(n.get("id").asText()),
                    n.get("email").asText(),
                    n.path("phoneNumber").asText(null),
                    hash,
                    n.get("fullName").asText(),
                    roles
            );
            acc.setEmailVerified(n.path("emailVerified").asBoolean(false));
            acc.setPhoneVerified(n.path("phoneVerified").asBoolean(false));
            if (n.path("identityVerified").asBoolean(false)) {
                acc.markIdentityVerified();
            }
            acc.setMfaEnabled(n.path("mfaEnabled").asBoolean(false));
            accounts.add(acc);
        }
        userRepo.saveAll(accounts);
        return accounts.size();
    }

    private int seedMembershipPlans(Path file) throws IOException {
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<MembershipPlan> plans = new ArrayList<>();
        for (JsonNode n : arr) {
            plans.add(new MembershipPlan(
                    UUID.fromString(n.get("id").asText()),
                    n.get("code").asText(),
                    n.get("audience").asText(),
                    n.get("name").asText(),
                    n.get("monthlyPriceCents").asLong(),
                    n.path("currency").asText("ZAR"),
                    n.get("description").asText(),
                    objectMapper.writeValueAsString(n.path("features")),
                    n.path("active").asBoolean(true),
                    n.path("indicativePricing").asBoolean(true)
            ));
        }
        planRepo.saveAll(plans);
        return plans.size();
    }

    private int seedProperties(Path file) throws IOException {
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<Property> props = new ArrayList<>();
        for (JsonNode n : arr) {
            Property p = new Property(
                    UUID.fromString(n.get("id").asText()),
                    UUID.fromString(n.get("landlordId").asText()),
                    n.get("title").asText(),
                    n.get("propertyType").asText(),
                    n.get("city").asText(),
                    n.get("suburb").asText(),
                    n.get("fullAddress").asText(),
                    n.get("description").asText(),
                    n.get("bedrooms").asInt(),
                    n.get("bathrooms").asInt(),
                    n.get("maxOccupancy").asInt(),
                    n.path("furnished").asBoolean(true),
                    objectMapper.writeValueAsString(n.path("amenities")),
                    n.path("houseRules").asText(null),
                    objectMapper.writeValueAsString(n.path("photos")),
                    PricingMode.valueOf(n.get("pricingMode").asText()),
                    n.get("rate14DayCents").asLong(),
                    nullableLong(n, "extraDayRateCents"),
                    nullableLong(n, "perNightRateCents"),
                    nullableLong(n, "monthlyTargetCents"),
                    n.path("cleaningFeeCents").asLong(0L),
                    nullableInt(n, "maxStayDays")
            );
            if (!n.path("latitude").isMissingNode() && !n.path("latitude").isNull()) {
                p.setCoordinates(n.get("latitude").asDouble(), n.get("longitude").asDouble());
            }
            if (n.path("level1Verified").asBoolean(false)) {
                p.approveLevel1DigitalVerification(true);
            }
            if (n.path("level2SafetyChecked").asBoolean(false)) {
                int daysAgo = n.path("inspectedDaysAgo").asInt(14);
                p.recordLevel2PhysicalSafetyPass(
                        Instant.now().minus(daysAgo, ChronoUnit.DAYS),
                        Instant.now().plus(365L - daysAgo, ChronoUnit.DAYS)
                );
            }
            props.add(p);
        }
        propertyRepo.saveAll(props);
        return props.size();
    }

    private int seedInspections(Path file) throws IOException {
        if (!Files.exists(file)) return 0;
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<PropertyInspection> list = new ArrayList<>();
        for (JsonNode n : arr) {
            list.add(new PropertyInspection(
                    UUID.fromString(n.get("id").asText()),
                    UUID.fromString(n.get("propertyId").asText()),
                    n.get("inspectionLevel").asText(),
                    UUID.fromString(n.get("inspectorId").asText()),
                    objectMapper.writeValueAsString(n.path("checklist")),
                    "[]",
                    n.get("outcome").asText(),
                    n.path("limitations").asText(null),
                    Instant.now().plus(350, ChronoUnit.DAYS)
            ));
        }
        inspectionRepo.saveAll(list);
        return list.size();
    }

    private int seedBookings(Path file) throws IOException {
        if (!Files.exists(file)) return 0;
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<Booking> list = new ArrayList<>();
        for (JsonNode n : arr) {
            Booking b = new Booking(
                    UUID.fromString(n.get("id").asText()),
                    UUID.fromString(n.get("propertyId").asText()),
                    UUID.fromString(n.get("tenantId").asText()),
                    LocalDate.parse(n.get("checkInDate").asText()),
                    LocalDate.parse(n.get("checkOutDate").asText()),
                    n.get("stayDays").asInt(),
                    n.path("guestsCount").asInt(1),
                    BookingStatus.valueOf(n.get("status").asText()),
                    "ZAR",
                    PricingMode.valueOf(n.get("pricingModeUsed").asText()),
                    n.get("accommodationAmountCents").asLong(),
                    n.get("platformFeeCents").asLong(),
                    n.get("cleaningFeeCents").asLong(),
                    0L,
                    n.get("totalDueCents").asLong(),
                    "{\"seeded\":true,\"currency\":\"ZAR\"}",
                    n.path("tenantNote").asText(null)
            );
            String landlordNote = n.path("landlordDecisionNote").asText(null);
            if (landlordNote != null && !landlordNote.isBlank()) {
                b.transitionTo(b.getStatus(), landlordNote, null);
            }
            list.add(b);
        }
        bookingRepo.saveAll(list);
        return list.size();
    }

    private int seedReviews(Path file) throws IOException {
        if (!Files.exists(file)) return 0;
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<Review> list = new ArrayList<>();
        for (JsonNode n : arr) {
            Review r = new Review(
                    UUID.fromString(n.get("id").asText()),
                    UUID.fromString(n.get("bookingId").asText()),
                    UUID.fromString(n.get("propertyId").asText()),
                    UUID.fromString(n.get("reviewerId").asText()),
                    UUID.fromString(n.get("revieweeId").asText()),
                    n.get("reviewDirection").asText(),
                    n.get("overallRating").asInt(),
                    objectMapper.writeValueAsString(n.path("ratingsBreakdown")),
                    n.get("comment").asText()
            );
            String response = n.path("publicResponse").asText(null);
            if (response != null && !response.isBlank()) {
                r.setPublicResponse(response);
            }
            list.add(r);
        }
        reviewRepo.saveAll(list);
        return list.size();
    }

    private int seedSafetyCases(Path file) throws IOException {
        if (!Files.exists(file)) return 0;
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<SafetyCase> list = new ArrayList<>();
        for (JsonNode n : arr) {
            SafetyCase sc = new SafetyCase(
                    UUID.fromString(n.get("id").asText()),
                    n.get("caseReference").asText(),
                    UUID.fromString(n.get("reporterId").asText()),
                    nullableUuid(n, "propertyId"),
                    nullableUuid(n, "bookingId"),
                    n.get("category").asText(),
                    n.path("severity").asText("MEDIUM"),
                    n.get("description").asText(),
                    n.path("preferredContactMethod").asText("EMAIL")
            );
            String status = n.path("status").asText("OPEN");
            UUID assignedTo = nullableUuid(n, "assignedToUserId");
            String notes = n.path("resolutionNotes").asText(null);
            if (!"OPEN".equals(status) || assignedTo != null || notes != null) {
                sc.triage(status, null, assignedTo, notes);
            }
            list.add(sc);
        }
        safetyCaseRepo.saveAll(list);
        return list.size();
    }

    private int seedNotifications(Path file) throws IOException {
        if (!Files.exists(file)) return 0;
        JsonNode arr = objectMapper.readTree(file.toFile());
        List<AppNotification> list = new ArrayList<>();
        for (JsonNode n : arr) {
            AppNotification notif = new AppNotification(
                    UUID.fromString(n.get("id").asText()),
                    UUID.fromString(n.get("userId").asText()),
                    n.get("eventType").asText(),
                    n.path("channel").asText("IN_APP"),
                    n.get("title").asText(),
                    n.get("body").asText()
            );
            if (n.path("read").asBoolean(false)) {
                notif.markRead();
            }
            list.add(notif);
        }
        notificationRepo.saveAll(list);
        return list.size();
    }

    private Long nullableLong(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return (v.isMissingNode() || v.isNull()) ? null : v.asLong();
    }

    private Integer nullableInt(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return (v.isMissingNode() || v.isNull()) ? null : v.asInt();
    }

    private UUID nullableUuid(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return (v.isMissingNode() || v.isNull() || v.asText().isBlank()) ? null : UUID.fromString(v.asText());
    }
}
