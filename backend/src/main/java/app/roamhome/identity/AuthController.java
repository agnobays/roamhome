package app.roamhome.identity;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.notification.NotificationService;
import app.roamhome.security.AuthenticatedUser;
import app.roamhome.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public AuthController(UserAccountRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService,
                          AuditService auditService,
                          NotificationService notificationService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(min = 2, max = 200) String fullName,
            String phoneNumber,
            String accountType, // TENANT or LANDLORD (privileged staff roles cannot self-register)
            Boolean termsAccepted
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UserProfileResponse(
            UUID id,
            String email,
            String fullName,
            String phoneNumber,
            Set<UserRole> roles,
            boolean emailVerified,
            boolean phoneVerified,
            boolean identityVerified,
            Instant identityVerifiedAt,
            boolean mfaEnabled,
            Instant memberSince
    ) {}

    public record AuthResponse(String accessToken, UserProfileResponse user) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DomainException(HttpStatus.CONFLICT, "EMAIL_EXISTS",
                    "An account with this email already exists.");
        }

        if (Boolean.FALSE.equals(request.termsAccepted())) {
            throw new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, "TERMS_REQUIRED",
                    "You must accept the RoamHome Terms, Privacy Notice, and Membership Terms.");
        }

        UserRole role = "LANDLORD".equalsIgnoreCase(request.accountType())
                ? UserRole.LANDLORD
                : UserRole.TENANT;

        UserAccount user = new UserAccount(
                UUID.randomUUID(),
                request.email(),
                request.phoneNumber(),
                passwordEncoder.encode(request.password()),
                request.fullName(),
                Set.of(role)
        );
        user.acceptTerms();
        userRepository.save(user);

        auditService.record(user.getId(), user.getEmail(), role.name(),
                "USER_REGISTERED", "UserAccount", user.getId().toString(),
                "{\"role\":\"" + role.name() + "\",\"termsAccepted\":true}");

        notificationService.dispatch(
                user.getId(),
                "USER_REGISTERED",
                "Welcome to RoamHome South Africa",
                "Your " + role.name().toLowerCase() + " account is ready. Complete contact OTP and identity verification to unlock verified 14+ day stays."
        );

        return new AuthResponse(jwtService.generateToken(user), toProfile(user));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        UserAccount user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS", "Invalid email or password."));

        if ("SUSPENDED".equalsIgnoreCase(user.getAccountStatus())) {
            throw new DomainException(HttpStatus.FORBIDDEN,
                    "ACCOUNT_SUSPENDED", "This account has been suspended. Contact RoamHome Support Ops.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new DomainException(HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS", "Invalid email or password.");
        }

        return new AuthResponse(jwtService.generateToken(user), toProfile(user));
    }

    @GetMapping("/me")
    public UserProfileResponse me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        UserAccount user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        return toProfile(user);
    }

    private UserProfileResponse toProfile(UserAccount user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhoneNumber(),
                user.getRoles(),
                user.isEmailVerified(),
                user.isPhoneVerified(),
                user.isIdentityVerified(),
                user.getIdentityVerifiedAt(),
                user.isMfaEnabled(),
                user.getCreatedAt()
        );
    }
}
