package app.roamhome.verification;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserAccount;
import app.roamhome.identity.UserAccountRepository;
import app.roamhome.identity.UserRole;
import app.roamhome.notification.NotificationService;
import app.roamhome.security.AuthenticatedUser;
import app.roamhome.storage.EvidenceCategory;
import app.roamhome.storage.EvidenceDocument;
import app.roamhome.storage.EvidenceDocumentRepository;
import app.roamhome.storage.EvidenceService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/verification")
public class VerificationController {

    private final ContactOtpService otpService;
    private final EvidenceService evidenceService;
    private final EvidenceDocumentRepository evidenceRepo;
    private final KycProviderPort kycProvider;
    private final VerificationCaseRepository caseRepo;
    private final LandlordProfileRepository landlordProfileRepo;
    private final UserAccountRepository userRepo;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public VerificationController(ContactOtpService otpService,
                                  EvidenceService evidenceService,
                                  EvidenceDocumentRepository evidenceRepo,
                                  KycProviderPort kycProvider,
                                  VerificationCaseRepository caseRepo,
                                  LandlordProfileRepository landlordProfileRepo,
                                  UserAccountRepository userRepo,
                                  AuditService auditService,
                                  NotificationService notificationService,
                                  ObjectMapper objectMapper) {
        this.otpService = otpService;
        this.evidenceService = evidenceService;
        this.evidenceRepo = evidenceRepo;
        this.kycProvider = kycProvider;
        this.caseRepo = caseRepo;
        this.landlordProfileRepo = landlordProfileRepo;
        this.userRepo = userRepo;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    public record SendOtpRequest(@NotBlank String channel, String destination) {}
    public record VerifyOtpRequest(@NotBlank String channel, @NotBlank String code) {}

    public record SubmitKycRequest(
            @NotBlank String documentType, // SA_SMART_ID, SA_ID_BOOK, PASSPORT
            boolean selfieLivenessCompleted,
            List<UUID> evidenceDocumentIds,
            String note
    ) {}

    public record SubmitLandlordAuthorityRequest(
            @NotBlank String entityType, // INDIVIDUAL, COMPANY, PROPERTY_MANAGER
            String legalEntityName,
            String registrationNumber,
            @NotBlank String authorityDocumentType, // TITLE_DEED, MANAGEMENT_MANDATE, OWNER_CONFIRMATION
            List<UUID> evidenceDocumentIds,
            String note
    ) {}

    public record ReviewDecisionRequest(
            @NotBlank String decision, // APPROVE, REJECT, REQUEST_MORE_INFO
            @NotBlank String reviewerNote
    ) {}

    public record EvidenceSummaryDto(
            UUID id,
            EvidenceCategory category,
            String originalFilename,
            String contentType,
            long sizeBytes,
            Instant createdAt
    ) {}

    public record VerificationCaseDto(
            UUID id,
            UUID userId,
            String applicantName,
            String applicantEmail,
            String caseType,
            String status,
            String documentType,
            String providerName,
            String providerReference,
            String livenessStatus,
            List<UUID> evidenceDocumentIds,
            String submissionNote,
            String reviewerNote,
            Instant reviewedAt,
            Instant createdAt
    ) {}

    // --- 1. Contact OTP Verification ---

    @PostMapping("/contact/send-otp")
    public ContactOtpService.OtpDispatchResponse sendOtp(@AuthenticationPrincipal AuthenticatedUser user,
                                                         @Valid @RequestBody SendOtpRequest req) {
        return otpService.sendOtp(user, req.channel(), req.destination());
    }

    @PostMapping("/contact/verify-otp")
    public Map<String, Object> verifyOtp(@AuthenticationPrincipal AuthenticatedUser user,
                                         @Valid @RequestBody VerifyOtpRequest req) {
        otpService.verifyOtp(user, req.channel(), req.code());
        notificationService.dispatch(
                user.id(),
                "CONTACT_VERIFIED",
                req.channel().toUpperCase() + " contact verified",
                "Your " + req.channel().toLowerCase() + " contact has been verified on RoamHome."
        );
        return Map.of("verified", true, "channel", req.channel().toUpperCase());
    }

    // --- 2. Private Evidence Vault (Role-gated & Audit-logged) ---

    @PostMapping(value = "/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EvidenceSummaryDto uploadEvidence(@AuthenticationPrincipal AuthenticatedUser user,
                                             @RequestParam("category") EvidenceCategory category,
                                             @RequestParam("file") MultipartFile file) {
        EvidenceDocument doc = evidenceService.upload(user, category, file);
        return toEvidenceDto(doc);
    }

    @GetMapping("/evidence/{id}/download")
    public ResponseEntity<byte[]> downloadEvidence(@AuthenticationPrincipal AuthenticatedUser user,
                                                   @PathVariable UUID id) {
        EvidenceService.DownloadedEvidence downloaded = evidenceService.download(user, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(downloaded.metadata().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + downloaded.metadata().getOriginalFilename() + "\"")
                .header("Cache-Control", "no-store, no-cache, must-revalidate")
                .body(downloaded.bytes());
    }

    // --- 3. Tenant / Landlord Identity KYC Submission ---

    @PostMapping("/kyc")
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationCaseDto submitKyc(@AuthenticationPrincipal AuthenticatedUser user,
                                         @Valid @RequestBody SubmitKycRequest req) {
        KycProviderPort.KycCheckResult kycResult = kycProvider.initiateCheck(
                user.id(), req.documentType(), req.selfieLivenessCompleted()
        );

        String caseType = user.hasRole(UserRole.LANDLORD) ? "LANDLORD_IDENTITY" : "TENANT_IDENTITY";
        VerificationCase vc = new VerificationCase(
                UUID.randomUUID(),
                user.id(),
                caseType,
                req.documentType(),
                kycResult.providerName(),
                kycResult.providerReference(),
                kycResult.livenessStatus(),
                writeUuidList(req.evidenceDocumentIds()),
                req.note()
        );
        caseRepo.save(vc);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "KYC_SUBMITTED", "VerificationCase", vc.getId().toString(),
                "{\"caseType\":\"" + caseType + "\",\"providerRef\":\"" + kycResult.providerReference() + "\"}");

        return toCaseDto(vc);
    }

    // --- 4. Landlord Authority-to-Let Onboarding ---

    @PostMapping("/landlord-authority")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public VerificationCaseDto submitLandlordAuthority(@AuthenticationPrincipal AuthenticatedUser user,
                                                       @Valid @RequestBody SubmitLandlordAuthorityRequest req) {
        LandlordProfile profile = landlordProfileRepo.findById(user.id())
                .map(existing -> {
                    existing.updateSubmission(req.entityType(), req.legalEntityName(), req.registrationNumber());
                    return existing;
                })
                .orElseGet(() -> new LandlordProfile(
                        user.id(), req.entityType(), req.legalEntityName(), req.registrationNumber()
                ));
        landlordProfileRepo.save(profile);

        VerificationCase vc = new VerificationCase(
                UUID.randomUUID(),
                user.id(),
                "LANDLORD_AUTHORITY",
                req.authorityDocumentType(),
                "MANUAL_AUTHORITY_REVIEW",
                "AUTH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                "NOT_REQUIRED",
                writeUuidList(req.evidenceDocumentIds()),
                req.note()
        );
        caseRepo.save(vc);

        auditService.record(user.id(), user.email(), user.roles().toString(),
                "LANDLORD_AUTHORITY_SUBMITTED", "VerificationCase", vc.getId().toString(),
                "{\"entityType\":\"" + req.entityType() + "\"}");

        return toCaseDto(vc);
    }

    // --- 5. Member's Own Verification Overview ---

    @GetMapping("/mine")
    public Map<String, Object> myVerificationOverview(@AuthenticationPrincipal AuthenticatedUser user) {
        UserAccount account = userRepo.findById(user.id())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        List<VerificationCaseDto> cases = caseRepo.findByUserIdOrderByCreatedAtDesc(user.id())
                .stream().map(this::toCaseDto).toList();
        List<EvidenceSummaryDto> docs = evidenceRepo.findByOwnerUserIdOrderByCreatedAtDesc(user.id())
                .stream().map(this::toEvidenceDto).toList();
        LandlordProfile landlordProfile = landlordProfileRepo.findById(user.id()).orElse(null);

        return Map.of(
                "emailVerified", account.isEmailVerified(),
                "phoneVerified", account.isPhoneVerified(),
                "identityVerified", account.isIdentityVerified(),
                "mfaEnabled", account.isMfaEnabled(),
                "landlordProfile", landlordProfile != null ? landlordProfile : Map.of(),
                "cases", cases,
                "evidenceDocuments", docs,
                "privacyGuarantee", "Raw identity and authority documents are encrypted in our private vault and are NEVER exposed to landlords or other tenants."
        );
    }

    // --- 6. Verification Reviewer & Admin Back-Office Queue ---

    @GetMapping("/review-queue")
    @PreAuthorize("hasAnyRole('VERIFICATION_REVIEWER','ADMIN')")
    public List<VerificationCaseDto> reviewQueue() {
        return caseRepo.findByStatusInOrderByCreatedAtAsc(List.of("PENDING", "MORE_INFO_REQUESTED"))
                .stream()
                .map(this::toCaseDto)
                .toList();
    }

    @PostMapping("/review-queue/{caseId}/decide")
    @PreAuthorize("hasAnyRole('VERIFICATION_REVIEWER','ADMIN')")
    public VerificationCaseDto decideCase(@PathVariable UUID caseId,
                                          @AuthenticationPrincipal AuthenticatedUser reviewer,
                                          @Valid @RequestBody ReviewDecisionRequest req) {
        VerificationCase vc = caseRepo.findById(caseId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CASE_NOT_FOUND",
                        "Verification case not found."));

        String normalized = req.decision().trim().toUpperCase();
        String newStatus = switch (normalized) {
            case "APPROVE" -> "APPROVED";
            case "REJECT" -> "REJECTED";
            case "REQUEST_MORE_INFO" -> "MORE_INFO_REQUESTED";
            default -> throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                    "Decision must be APPROVE, REJECT, or REQUEST_MORE_INFO.");
        };

        vc.decide(reviewer.id(), newStatus, req.reviewerNote());
        caseRepo.save(vc);

        if ("APPROVED".equals(newStatus)) {
            if ("TENANT_IDENTITY".equals(vc.getCaseType()) || "LANDLORD_IDENTITY".equals(vc.getCaseType())) {
                userRepo.findById(vc.getUserId()).ifPresent(u -> {
                    u.markIdentityVerified();
                    userRepo.save(u);
                });
            } else if ("LANDLORD_AUTHORITY".equals(vc.getCaseType())) {
                landlordProfileRepo.findById(vc.getUserId()).ifPresent(lp -> {
                    lp.setAuthorityStatus("VERIFIED");
                    landlordProfileRepo.save(lp);
                });
            }
        } else if ("REJECTED".equals(newStatus) && "LANDLORD_AUTHORITY".equals(vc.getCaseType())) {
            landlordProfileRepo.findById(vc.getUserId()).ifPresent(lp -> {
                lp.setAuthorityStatus("REJECTED");
                landlordProfileRepo.save(lp);
            });
        }

        auditService.record(reviewer.id(), reviewer.email(), reviewer.roles().toString(),
                "VERIFICATION_CASE_" + newStatus, "VerificationCase", vc.getId().toString(),
                "{\"caseType\":\"" + vc.getCaseType() + "\",\"applicantId\":\"" + vc.getUserId() + "\"}");

        notificationService.dispatch(
                vc.getUserId(),
                "VERIFICATION_STATUS_" + newStatus,
                "Verification update (" + vc.getCaseType().replace('_', ' ') + "): " + newStatus,
                req.reviewerNote()
        );

        return toCaseDto(vc);
    }

    private EvidenceSummaryDto toEvidenceDto(EvidenceDocument d) {
        return new EvidenceSummaryDto(
                d.getId(), d.getCategory(), d.getOriginalFilename(),
                d.getContentType(), d.getSizeBytes(), d.getCreatedAt()
        );
    }

    private VerificationCaseDto toCaseDto(VerificationCase vc) {
        UserAccount applicant = userRepo.findById(vc.getUserId()).orElse(null);
        return new VerificationCaseDto(
                vc.getId(),
                vc.getUserId(),
                applicant != null ? applicant.getFullName() : "Member",
                applicant != null ? applicant.getEmail() : "",
                vc.getCaseType(),
                vc.getStatus(),
                vc.getDocumentType(),
                vc.getProviderName(),
                vc.getProviderReference(),
                vc.getLivenessStatus(),
                readUuidList(vc.getEvidenceDocumentIdsJson()),
                vc.getSubmissionNote(),
                vc.getReviewerNote(),
                vc.getReviewedAt(),
                vc.getCreatedAt()
        );
    }

    private String writeUuidList(List<UUID> ids) {
        try {
            return objectMapper.writeValueAsString(ids != null ? ids : List.of());
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<UUID> readUuidList(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
