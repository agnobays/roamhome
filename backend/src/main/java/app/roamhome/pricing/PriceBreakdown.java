package app.roamhome.pricing;

import java.time.LocalDate;

public record PriceBreakdown(
        LocalDate checkInDate,
        LocalDate checkOutDate,
        int stayDays,
        PricingMode pricingMode,
        String currency,
        long accommodationAmountCents,
        long platformFeeCents,
        int platformFeeBps,
        long cleaningFeeCents,
        long depositAmountCents,
        long totalDueCents,
        String calculationSummary,
        String membershipSeparationNotice
) {}
