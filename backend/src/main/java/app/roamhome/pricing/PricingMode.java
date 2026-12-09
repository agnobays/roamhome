package app.roamhome.pricing;

/**
 * Configurable landlord pricing modes (PRD Section 5 - Open Product Decision).
 * Allows switching pricing behaviour per property without rewriting the booking engine.
 */
public enum PricingMode {
    /** Fixed 14-day base rate + prorated daily rate for days beyond 14. */
    HYBRID_14_DAY_BASE,
    /** Straight per-night rate multiplied by actual stay days (14-day minimum still applies). */
    PER_NIGHT,
    /** Monthly rental target prorated using exact calendar days in each spanned month. */
    MONTHLY_TARGET_PRORATED
}
