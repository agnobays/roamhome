package app.roamhome.pricing;

import app.roamhome.admin.PlatformSettingsService;
import app.roamhome.common.DomainException;
import app.roamhome.common.RoamHomeProperties;
import app.roamhome.property.Property;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * Date-aware, calendar-accurate, configurable hybrid pricing engine.
 * Enforces the core 14 consecutive calendar day rule and separates accommodation,
 * platform fee, cleaning, and membership billing.
 */
@Service
public class PricingEngineService {

    private static final int HARD_MINIMUM_STAY_DAYS = 14;
    private static final String MEMBERSHIP_NOTICE =
            "RoamHome membership fees are billed separately and are never included in accommodation rent totals.";

    private final RoamHomeProperties properties;
    private final PlatformSettingsService settingsService;

    public PricingEngineService(RoamHomeProperties properties) {
        this(properties, null);
    }

    @Autowired
    public PricingEngineService(RoamHomeProperties properties,
                                @Autowired(required = false) PlatformSettingsService settingsService) {
        this.properties = properties;
        this.settingsService = settingsService;
    }

    public PriceBreakdown calculate(Property property, LocalDate checkIn, LocalDate checkOut) {
        validateDates(property, checkIn, checkOut);
        int stayDays = (int) ChronoUnit.DAYS.between(checkIn, checkOut);

        PricingMode mode = property.getPricingMode() != null
                ? property.getPricingMode()
                : PricingMode.HYBRID_14_DAY_BASE;

        long accommodationCents;
        String summary;

        switch (mode) {
            case HYBRID_14_DAY_BASE -> {
                long base14 = property.getRate14DayCents();
                int extraDays = stayDays - HARD_MINIMUM_STAY_DAYS;
                long extraDayRate = property.getExtraDayRateCents() != null
                        ? property.getExtraDayRateCents()
                        : divideRounded(base14, HARD_MINIMUM_STAY_DAYS);
                accommodationCents = base14 + (extraDayRate * extraDays);
                summary = extraDays == 0
                        ? "14-day base rate"
                        : "14-day base rate + " + extraDays + " extra calendar day(s)";
            }
            case PER_NIGHT -> {
                long nightly = property.getPerNightRateCents() != null
                        ? property.getPerNightRateCents()
                        : divideRounded(property.getRate14DayCents(), HARD_MINIMUM_STAY_DAYS);
                accommodationCents = nightly * stayDays;
                summary = stayDays + " calendar nights at per-night rate";
            }
            case MONTHLY_TARGET_PRORATED -> {
                long monthlyTarget = property.getMonthlyTargetCents() != null
                        ? property.getMonthlyTargetCents()
                        : property.getRate14DayCents() * 2;
                accommodationCents = calculateCalendarProratedMonthly(monthlyTarget, checkIn, checkOut);
                summary = stayDays + " calendar days prorated by exact days in each spanned month";
            }
            default -> throw new DomainException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PRICING_MODE",
                    "Unsupported pricing mode: " + mode);
        }

        int feeBps = settingsService != null
                ? settingsService.getEffectivePlatformFeeBps()
                : properties.pricing().defaultPlatformFeeBps();
        long platformFeeCents = BigDecimal.valueOf(accommodationCents)
                .multiply(BigDecimal.valueOf(feeBps))
                .divide(BigDecimal.valueOf(10_000), 0, RoundingMode.HALF_UP)
                .longValue();

        long cleaningFeeCents = Math.max(0L, property.getCleaningFeeCents());
        // Regulatory caution (PRD Section 9): deposits disabled until legal/PSP approval.
        long depositCents = 0L;
        long totalDueCents = accommodationCents + platformFeeCents + cleaningFeeCents + depositCents;

        return new PriceBreakdown(
                checkIn,
                checkOut,
                stayDays,
                mode,
                properties.pricing().currency(),
                accommodationCents,
                platformFeeCents,
                feeBps,
                cleaningFeeCents,
                depositCents,
                totalDueCents,
                summary,
                MEMBERSHIP_NOTICE
        );
    }

    public void validateDates(Property property, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "DATES_REQUIRED",
                    "Both check-in and check-out dates are required.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_DATE_RANGE",
                    "Check-out date must be after check-in date.");
        }
        long stayDays = ChronoUnit.DAYS.between(checkIn, checkOut);
        int enforcedMin = Math.max(HARD_MINIMUM_STAY_DAYS,
                Math.max(properties.booking().minimumStayDays(), property.getMinStayDays()));
        if (stayDays < enforcedMin) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "MINIMUM_STAY_VIOLATION",
                    "Every RoamHome accommodation booking must be at least " + enforcedMin
                            + " consecutive calendar days (requested: " + stayDays + " days).");
        }
        if (property.getMaxStayDays() != null && stayDays > property.getMaxStayDays()) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "MAXIMUM_STAY_VIOLATION",
                    "Requested stay of " + stayDays + " days exceeds this property's maximum of "
                            + property.getMaxStayDays() + " days.");
        }
    }

    /**
     * Prorates a monthly target across exact calendar days per month
     * (never assumes every month equals 28 or 30 days).
     */
    private long calculateCalendarProratedMonthly(long monthlyTargetCents,
                                                  LocalDate checkIn,
                                                  LocalDate checkOut) {
        BigDecimal total = BigDecimal.ZERO;
        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            YearMonth ym = YearMonth.from(cursor);
            LocalDate nextMonthStart = ym.plusMonths(1).atDay(1);
            LocalDate segmentEnd = nextMonthStart.isBefore(checkOut) ? nextMonthStart : checkOut;
            long daysInSegment = ChronoUnit.DAYS.between(cursor, segmentEnd);
            int daysInMonth = ym.lengthOfMonth();

            BigDecimal segmentAmount = BigDecimal.valueOf(monthlyTargetCents)
                    .multiply(BigDecimal.valueOf(daysInSegment))
                    .divide(BigDecimal.valueOf(daysInMonth), 6, RoundingMode.HALF_UP);
            total = total.add(segmentAmount);
            cursor = segmentEnd;
        }
        return total.setScale(0, RoundingMode.HALF_UP).longValue();
    }

    private long divideRounded(long amount, int divisor) {
        return BigDecimal.valueOf(amount)
                .divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_UP)
                .longValue();
    }
}
