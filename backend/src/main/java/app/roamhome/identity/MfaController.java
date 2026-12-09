package app.roamhome.identity;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.security.AuthenticatedUser;
import app.roamhome.security.TotpService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/mfa")
public class MfaController {

    private final TotpService totpService;
    private final UserMfaSecretRepository mfaRepo;
    private final UserAccountRepository userRepo;
    private final AuditService auditService;

    public MfaController(TotpService totpService,
                         UserMfaSecretRepository mfaRepo,
                         UserAccountRepository userRepo,
                         AuditService auditService) {
        this.totpService = totpService;
        this.mfaRepo = mfaRepo;
        this.userRepo = userRepo;
        this.auditService = auditService;
    }

    public record ConfirmMfaRequest(@NotBlank String code) {}

    @PostMapping("/enroll")
    public Map<String, Object> enroll(@AuthenticationPrincipal AuthenticatedUser user) {
        String secret = totpService.generateBase32Secret();
        UserMfaSecret mfaSecret = new UserMfaSecret(user.id(), secret);
        mfaRepo.save(mfaSecret);

        return Map.of(
                "secret", secret,
                "otpAuthUri", totpService.buildOtpAuthUri(user.email(), secret),
                "instructions", "Scan or enter this secret into Google Authenticator, Authy, or Microsoft Authenticator, then confirm with the 6-digit code."
        );
    }

    @PostMapping("/confirm")
    public Map<String, Object> confirm(@AuthenticationPrincipal AuthenticatedUser user,
                                       @Valid @RequestBody ConfirmMfaRequest req) {
        UserMfaSecret mfaSecret = mfaRepo.findById(user.id())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MFA_NOT_ENROLLED",
                        "Start MFA enrollment first."));

        if (!totpService.verifyCode(mfaSecret.getBase32Secret(), req.code())) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_TOTP_CODE",
                    "Invalid 6-digit authenticator code.");
        }

        mfaSecret.confirm();
        mfaRepo.save(mfaSecret);

        userRepo.findById(user.id()).ifPresent(account -> {
            account.setMfaEnabled(true);
            userRepo.save(account);
        });

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "MFA_TOTP_ENABLED", "UserAccount", user.id().toString(), "{}");

        return Map.of("mfaEnabled", true);
    }
}
