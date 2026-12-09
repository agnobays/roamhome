package app.roamhome.common;

import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.identity.UserRole;
import app.roamhome.membership.MembershipPlan;
import app.roamhome.membership.MembershipPlanRepository;
import app.roamhome.pricing.PricingMode;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Seeds authentic South African demo accounts, membership plans, and verified listings
 * when running under the zero-Docker "local" profile.
 */
@Component
@Profile("local")
public class LocalSeedDataRunner implements CommandLineRunner {

    private final UserAccountRepository userRepo;
    private final MembershipPlanRepository planRepo;
    private final PropertyRepository propertyRepo;
    private final PasswordEncoder passwordEncoder;

    public LocalSeedDataRunner(UserAccountRepository userRepo,
                               MembershipPlanRepository planRepo,
                               PropertyRepository propertyRepo,
                               PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.planRepo = planRepo;
        this.propertyRepo = propertyRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepo.count() > 0) {
            return;
        }

        String hash = passwordEncoder.encode("RoamHome2026!");

        UserAccount tenant = new UserAccount(
                UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1"),
                "thabo.tenant@roamhome.app", "+27 82 555 0101", hash,
                "Thabo Mokoena", Set.of(UserRole.TENANT));
        tenant.setEmailVerified(true);
        tenant.markIdentityVerified();

        UserAccount landlord = new UserAccount(
                UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1"),
                "naledi.landlord@roamhome.app", "+27 83 555 0202", hash,
                "Naledi van der Merwe", Set.of(UserRole.LANDLORD));
        landlord.setEmailVerified(true);
        landlord.markIdentityVerified();

        UserAccount reviewer = new UserAccount(
                UUID.fromString("cccccccc-cccc-cccc-cccc-ccccccccccc1"),
                "reviewer@roamhome.app", "+27 84 555 0303", hash,
                "Sipho Dlamini", Set.of(UserRole.VERIFICATION_REVIEWER));
        reviewer.setEmailVerified(true);
        reviewer.setMfaEnabled(true);

        UserAccount admin = new UserAccount(
                UUID.fromString("dddddddd-dddd-dddd-dddd-ddddddddddd1"),
                "admin@roamhome.app", "+27 81 555 0404", hash,
                "RoamHome Admin", Set.of(UserRole.ADMIN));
        admin.setEmailVerified(true);
        admin.setMfaEnabled(true);

        userRepo.saveAll(List.of(tenant, landlord, reviewer, admin));

        planRepo.saveAll(List.of(
                new MembershipPlan(UUID.fromString("11111111-1111-1111-1111-111111111101"),
                        "TENANT_BASIC", "TENANT", "Basic", 12000, "ZAR",
                        "Access verified 14+ day flexible homes across South Africa with a portable Trust Passport.",
                        "[\"Verified 14+ day listings across South Africa\",\"Identity verification & RoamHome Trust Passport\",\"Digital booking agreements & transparent breakdown\",\"Standard member support\"]",
                        true, true),
                new MembershipPlan(UUID.fromString("11111111-1111-1111-1111-111111111102"),
                        "TENANT_PLUS", "TENANT", "Plus", 21000, "ZAR",
                        "Built for flexible young professionals and students moving between cities.",
                        "[\"Everything in Basic\",\"Priority waitlist matching alerts\",\"Faster verification & stay extension support\",\"Downloadable Trust Passport rental history statements\",\"Enhanced support\"]",
                        true, true),
                new MembershipPlan(UUID.fromString("11111111-1111-1111-1111-111111111103"),
                        "TENANT_PREMIUM", "TENANT", "Premium", 35000, "ZAR",
                        "Maximum mobility with priority assistance across the RoamHome network.",
                        "[\"Everything in Plus\",\"Priority access to newly verified homes\",\"Dedicated relocation & extension coordination\",\"Priority Safety Centre & concierge support\"]",
                        true, true),
                new MembershipPlan(UUID.fromString("22222222-2222-2222-2222-222222222201"),
                        "LANDLORD_STARTER", "LANDLORD", "Starter", 0, "ZAR",
                        "List your verified property and attract quality 14+ day stays.",
                        "[\"Up to 2 verified properties\",\"14+ day booking engine & availability calendar\",\"Tenant Trust Passport review\",\"Digital agreements & payout statements\"]",
                        true, true),
                new MembershipPlan(UUID.fromString("22222222-2222-2222-2222-222222222202"),
                        "LANDLORD_PROFESSIONAL", "LANDLORD", "Professional", 49000, "ZAR",
                        "Tools for active landlords and multi-unit hosts.",
                        "[\"Up to 10 verified properties\",\"Rental target attainment analytics\",\"Check-in/out condition reports & maintenance tracking\",\"Priority verification & listing support\"]",
                        true, true),
                new MembershipPlan(UUID.fromString("22222222-2222-2222-2222-222222222203"),
                        "LANDLORD_PORTFOLIO", "LANDLORD", "Portfolio", 125000, "ZAR",
                        "Portfolio management for property managers and institutional hosts.",
                        "[\"Unlimited properties & team permissions\",\"Dedicated portfolio analytics & statements\",\"Custom payout reporting & SLA support\",\"Physical safety inspection scheduling\"]",
                        true, true)
        ));

        Property seaPoint = new Property(
                UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1"),
                landlord.getId(),
                "Sea Point Ocean-Breeze Loft",
                "Apartment",
                "Cape Town",
                "Sea Point",
                "42 Main Road, Sea Point, Cape Town, 8005",
                "Bright, modern furnished 1-bedroom apartment steps from the Sea Point Promenade. Fibre Wi-Fi, inverter backup power, dedicated workspace, and biometric building access.",
                1, 1, 2, true,
                "[\"Uncapped Fibre Wi-Fi\",\"Inverter Backup Power\",\"Dedicated Workspace\",\"24/7 Security\",\"Washer/Dryer\",\"Ocean Promenade Walk\"]",
                "Quiet hours 22:00–07:00. No smoking indoors. Minimum stay 14 consecutive days.",
                "[\"https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=1200&q=80\",\"https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?auto=format&fit=crop&w=1200&q=80\"]",
                PricingMode.HYBRID_14_DAY_BASE,
                650000L, 45000L, null, 1300000L, 45000L, 180
        );
        seaPoint.setCoordinates(-33.9188, 18.3879);
        seaPoint.approveLevel1DigitalVerification(true);
        seaPoint.recordLevel2PhysicalSafetyPass(Instant.now().minus(14, ChronoUnit.DAYS),
                Instant.now().plus(351, ChronoUnit.DAYS));

        Property rosebank = new Property(
                UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee2"),
                landlord.getId(),
                "Rosebank Gautrain Executive Studio",
                "Studio",
                "Johannesburg",
                "Rosebank",
                "18 Cradock Avenue, Rosebank, Johannesburg, 2196",
                "Walkable 4-minute stroll to Rosebank Gautrain Station. Ideal for consultants, remote workers, and relocating professionals needing 14+ day stays with full solar backup.",
                1, 1, 2, true,
                "[\"Uncapped Fibre Wi-Fi\",\"Solar + Battery Backup\",\"Gym Access\",\"Secure Basement Parking\",\"Gautrain 4 min walk\"]",
                "No parties or events. Registered guests only. Minimum stay 14 consecutive days.",
                "[\"https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?auto=format&fit=crop&w=1200&q=80\",\"https://images.unsplash.com/photo-1484154218962-a197022b5858?auto=format&fit=crop&w=1200&q=80\"]",
                PricingMode.HYBRID_14_DAY_BASE,
                600000L, 42000L, null, 1200000L, 35000L, 180
        );
        rosebank.setCoordinates(-26.1467, 28.0416);
        rosebank.approveLevel1DigitalVerification(true);
        rosebank.recordLevel2PhysicalSafetyPass(Instant.now().minus(30, ChronoUnit.DAYS),
                Instant.now().plus(335, ChronoUnit.DAYS));

        Property hatfield = new Property(
                UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee3"),
                landlord.getId(),
                "Hatfield Modern Student & Postgrad Suite",
                "Student Suite",
                "Pretoria",
                "Hatfield",
                "112 Burnett Street, Hatfield, Pretoria, 0028",
                "Purpose-built furnished study suite near University of Pretoria and Hatfield Gautrain. High-speed fibre, study desk, prepaid utilities included in disclosed costs.",
                1, 1, 1, true,
                "[\"High-Speed Fibre\",\"Study Desk\",\"24/7 Guarded Access\",\"Laundry Room\",\"Solar Backup\"]",
                "Quiet study-friendly building. Single occupancy. Minimum stay 14 consecutive days.",
                "[\"https://images.unsplash.com/photo-1554995207-c18c203602cb?auto=format&fit=crop&w=1200&q=80\"]",
                PricingMode.MONTHLY_TARGET_PRORATED,
                420000L, null, null, 850000L, 25000L, 365
        );
        hatfield.setCoordinates(-25.7487, 28.2380);
        hatfield.approveLevel1DigitalVerification(true);
        // Intentionally Level 1 Digital only (no Level 2 physical inspection yet) to show distinct badges!

        Property umhlanga = new Property(
                UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee4"),
                landlord.getId(),
                "Umhlanga Ridge Coastal 2-Bed Apartment",
                "Apartment",
                "Durban",
                "Umhlanga Ridge",
                "7 Palm Boulevard, Umhlanga Ridge, Durban, 4319",
                "Air-conditioned 2-bedroom apartment overlooking Umhlanga Ridge with pool access, secure undercover parking, and fibre internet for effortless coastal remote work.",
                2, 2, 4, true,
                "[\"Air Conditioning\",\"Swimming Pool\",\"Uncapped Fibre Wi-Fi\",\"2 Secure Parking Bays\",\"Balcony\"]",
                "Family & remote-work friendly. No smoking indoors. Minimum stay 14 consecutive days.",
                "[\"https://images.unsplash.com/photo-1512917774080-9991f1c4c750?auto=format&fit=crop&w=1200&q=80\"]",
                PricingMode.HYBRID_14_DAY_BASE,
                740000L, 50000L, null, 1480000L, 50000L, 180
        );
        umhlanga.setCoordinates(-29.7267, 31.0664);
        umhlanga.approveLevel1DigitalVerification(true);
        umhlanga.recordLevel2PhysicalSafetyPass(Instant.now().minus(7, ChronoUnit.DAYS),
                Instant.now().plus(358, ChronoUnit.DAYS));

        propertyRepo.saveAll(List.of(seaPoint, rosebank, hatfield, umhlanga));
    }
}
