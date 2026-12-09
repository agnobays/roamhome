package app.roamhome.pricing;

import app.roamhome.common.DomainException;
import app.roamhome.common.RoamHomeProperties;
import app.roamhome.property.Property;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingEngineTest {

    private PricingEngineService pricingEngine;

    @BeforeEach
    void setUp() {
        RoamHomeProperties props = new RoamHomeProperties(
                new RoamHomeProperties.Security("x".repeat(64), 60, List.of("*")),
                new RoamHomeProperties.Booking(14, 24, "Africa/Johannesburg"),
                new RoamHomeProperties.Pricing(500, "ZAR"),
                new RoamHomeProperties.Compliance(false, false)
        );
        pricingEngine = new PricingEngineService(props);
    }

    @Test
    void rejectsStaysShorterThan14ConsecutiveDays() {
        Property property = sampleProperty(PricingMode.HYBRID_14_DAY_BASE, 600_000L, 42_000L, 1_200_000L);
        LocalDate checkIn = LocalDate.of(2026, 6, 1);
        LocalDate checkOut = LocalDate.of(2026, 6, 14); // 13 days

        assertThatThrownBy(() -> pricingEngine.calculate(property, checkIn, checkOut))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("14 consecutive calendar days");
    }

    @Test
    void calculatesHybrid14DayBasePlusExtraDaysWithSeparatedFees() {
        Property property = sampleProperty(PricingMode.HYBRID_14_DAY_BASE, 600_000L, 42_000L, 1_200_000L);
        LocalDate checkIn = LocalDate.of(2026, 6, 1);
        LocalDate checkOut = LocalDate.of(2026, 6, 19); // 18 days = 14 base + 4 extra

        PriceBreakdown breakdown = pricingEngine.calculate(property, checkIn, checkOut);

        assertThat(breakdown.stayDays()).isEqualTo(18);
        assertThat(breakdown.accommodationAmountCents()).isEqualTo(600_000L + (4 * 42_000L)); // R7,680.00
        assertThat(breakdown.platformFeeCents()).isEqualTo(38_400L); // 5% of R7,680
        assertThat(breakdown.cleaningFeeCents()).isEqualTo(35_000L);
        assertThat(breakdown.depositAmountCents()).isZero(); // regulatory flag off
        assertThat(breakdown.totalDueCents()).isEqualTo(768_000L + 38_400L + 35_000L);
        assertThat(breakdown.membershipSeparationNotice()).contains("billed separately");
    }

    @Test
    void proratesMonthlyTargetUsingExactCalendarDaysAcrossMonthBoundary() {
        Property property = sampleProperty(PricingMode.MONTHLY_TARGET_PRORATED, 600_000L, null, 1_200_000L);
        // Full February in non-leap year 2027 (28 days) vs full March 2027 (31 days)
        PriceBreakdown febFull = pricingEngine.calculate(
                property, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 3, 1));
        PriceBreakdown marFull = pricingEngine.calculate(
                property, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 4, 1));

        assertThat(febFull.stayDays()).isEqualTo(28);
        assertThat(febFull.accommodationAmountCents()).isEqualTo(1_200_000L);
        assertThat(marFull.stayDays()).isEqualTo(31);
        assertThat(marFull.accommodationAmountCents()).isEqualTo(1_200_000L);
    }

    private Property sampleProperty(PricingMode mode, long rate14, Long extraDay, Long monthlyTarget) {
        return new Property(
                UUID.randomUUID(), UUID.randomUUID(), "Test Rosebank Loft", "Studio",
                "Johannesburg", "Rosebank", "18 Cradock Ave", "Desc",
                1, 1, 2, true, "[]", "", "[]",
                mode, rate14, extraDay, null, monthlyTarget, 35_000L, 180
        );
    }
}
