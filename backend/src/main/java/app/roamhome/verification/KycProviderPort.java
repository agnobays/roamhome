package app.roamhome.verification;

import java.util.UUID;

/**
 * Port interface for South African Identity / KYC providers (e.g. Smile ID, VerifyNow, WhoYou, Didit).
 */
public interface KycProviderPort {

    record KycCheckResult(
            String providerName,
            String providerReference,
            String livenessStatus, // PASSED, MANUAL_REVIEW, NOT_REQUIRED
            String summary
    ) {}

    KycCheckResult initiateCheck(UUID userId, String documentType, boolean selfieLivenessRequested);
}
