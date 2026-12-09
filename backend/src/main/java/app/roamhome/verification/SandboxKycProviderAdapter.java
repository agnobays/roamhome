package app.roamhome.verification;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Sandbox KYC adapter mimicking Smile ID / VerifyNow handoff while awaiting live provider credentials.
 */
@Component
public class SandboxKycProviderAdapter implements KycProviderPort {

    @Override
    public KycCheckResult initiateCheck(UUID userId, String documentType, boolean selfieLivenessRequested) {
        String ref = "SBX-KYC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String liveness = selfieLivenessRequested ? "PASSED" : "MANUAL_REVIEW";
        return new KycCheckResult(
                "SANDBOX_SA_KYC",
                ref,
                liveness,
                "Sandbox identity verification check recorded for " + documentType + "; queued for human reviewer approval."
        );
    }
}
