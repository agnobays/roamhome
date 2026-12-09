package app.roamhome.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "roamhome")
public record RoamHomeProperties(
        Security security,
        Booking booking,
        Pricing pricing,
        Compliance compliance
) {
    public record Security(
            String jwtSecret,
            long jwtExpirationMinutes,
            List<String> corsAllowedOrigins
    ) {}

    public record Booking(
            int minimumStayDays,
            int defaultHoldHours,
            String defaultTimezone
    ) {}

    public record Pricing(
            int defaultPlatformFeeBps,
            String currency
    ) {}

    public record Compliance(
            boolean customerWalletEnabled,
            boolean depositsEnabled
    ) {}
}
