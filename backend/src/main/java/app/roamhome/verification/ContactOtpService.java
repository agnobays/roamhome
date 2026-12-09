package app.roamhome.verification;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.security.AuthenticatedUser;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class ContactOtpService {

    private static final int MAX_ATTEMPTS = 5;
    private final SecureRandom random = new SecureRandom();
    private final ContactVerificationRepository otpRepo;
    private final UserAccountRepository userRepo;
    private final AuditService auditService;
    private final Environment environment;

    public ContactOtpService(ContactVerificationRepository otpRepo,
                             UserAccountRepository userRepo,
                             AuditService auditService,
                             Environment environment) {
        this.otpRepo = otpRepo;
        this.userRepo = userRepo;
        this.auditService = auditService;
        this.environment = environment;
    }

    public record OtpDispatchResponse(
            UUID verificationId,
            String channel,
            String destination,
            Instant expiresAt,
            String devOtpPreview // Populated only in local profile for developer testing
    ) {}

    @Transactional
    public OtpDispatchResponse sendOtp(AuthenticatedUser actor, String channel, String destination) {
        String normalizedChannel = channel.trim().toUpperCase();
        if (!normalizedChannel.equals("EMAIL") && !normalizedChannel.equals("MOBILE")) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_CHANNEL",
                    "Channel must be EMAIL or MOBILE.");
        }

        UserAccount user = userRepo.findById(actor.id())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        String target = (destination != null && !destination.isBlank())
                ? destination.trim()
                : ("EMAIL".equals(normalizedChannel) ? user.getEmail() : user.getPhoneNumber());

        if (target == null || target.isBlank()) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "DESTINATION_REQUIRED",
                    "Please provide a valid " + normalizedChannel.toLowerCase() + " to verify.");
        }

        String otp = String.format("%06d", random.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plus(10, ChronoUnit.MINUTES);

        ContactVerification entity = new ContactVerification(
                UUID.randomUUID(), user.getId(), normalizedChannel, target, hashOtp(user.getId(), otp), expiresAt
        );
        otpRepo.save(entity);

        if ("MOBILE".equals(normalizedChannel) && !target.equals(user.getPhoneNumber())) {
            user.setPhoneNumber(target);
            userRepo.save(user);
        }

        boolean isLocal = Arrays.asList(environment.getActiveProfiles()).contains("local");
        return new OtpDispatchResponse(
                entity.getId(),
                normalizedChannel,
                target,
                expiresAt,
                isLocal ? otp : null
        );
    }

    @Transactional
    public void verifyOtp(AuthenticatedUser actor, String channel, String code) {
        String normalizedChannel = channel.trim().toUpperCase();
        ContactVerification record = otpRepo.findTopByUserIdAndChannelOrderByCreatedAtDesc(actor.id(), normalizedChannel)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "OTP_NOT_FOUND",
                        "No active verification code found. Please request a new code."));

        if (record.getVerifiedAt() != null) {
            return;
        }
        if (Instant.now().isAfter(record.getExpiresAt())) {
            throw new DomainException(HttpStatus.GONE, "OTP_EXPIRED", "Verification code has expired.");
        }
        if (record.getAttempts() >= MAX_ATTEMPTS) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "OTP_LOCKED",
                    "Too many failed attempts. Please request a new verification code.");
        }

        record.incrementAttempts();
        String expected = hashOtp(actor.id(), code.trim());
        if (!expected.equals(record.getOtpHash())) {
            otpRepo.save(record);
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "OTP_INVALID",
                    "Invalid verification code.");
        }

        record.markVerified();
        otpRepo.save(record);

        UserAccount user = userRepo.findById(actor.id())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        if ("EMAIL".equals(normalizedChannel)) {
            user.setEmailVerified(true);
        } else {
            user.setPhoneVerified(true);
        }
        userRepo.save(user);

        auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                "CONTACT_VERIFIED_" + normalizedChannel, "UserAccount", user.getId().toString(),
                "{\"channel\":\"" + normalizedChannel + "\"}");
    }

    private String hashOtp(UUID userId, String otp) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((userId + ":" + otp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
