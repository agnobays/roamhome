package app.roamhome.storage;

import app.roamhome.common.AuditService;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserRole;
import app.roamhome.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

@Service
public class EvidenceService {

    private static final long MAX_BYTES = 10 * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf", "image/jpeg", "image/png", "image/webp"
    );

    private final EvidenceStoragePort storagePort;
    private final EvidenceDocumentRepository repository;
    private final AuditService auditService;

    public EvidenceService(EvidenceStoragePort storagePort,
                           EvidenceDocumentRepository repository,
                           AuditService auditService) {
        this.storagePort = storagePort;
        this.repository = repository;
        this.auditService = auditService;
    }

    public record DownloadedEvidence(EvidenceDocument metadata, byte[] bytes) {}

    @Transactional
    public EvidenceDocument upload(AuthenticatedUser owner, EvidenceCategory category, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Please attach a non-empty file.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new DomainException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "Maximum file size is 10 MB.");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new DomainException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                    "Only PDF, JPEG, PNG, and WEBP documents are accepted.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "FILE_READ_ERROR", "Unable to read uploaded file.");
        }

        UUID docId = UUID.randomUUID();
        String safeName = sanitizeFilename(file.getOriginalFilename());
        String storageKey = category.name().toLowerCase() + "/" + owner.id() + "/" + docId + "_" + safeName;
        String checksum = sha256(bytes);

        storagePort.store(storageKey, bytes, contentType);
        EvidenceDocument doc = new EvidenceDocument(
                docId, owner.id(), category, safeName, contentType, bytes.length, storageKey, checksum
        );
        repository.save(doc);

        auditService.record(owner.id(), owner.email(), owner.roles().toString(),
                "EVIDENCE_UPLOADED", "EvidenceDocument", docId.toString(),
                "{\"category\":\"" + category.name() + "\",\"sizeBytes\":" + bytes.length + "}");

        return doc;
    }

    /**
     * Strict POPIA & least-privilege access control:
     * - Owner may view their own uploaded documents.
     * - VERIFICATION_REVIEWER and ADMIN may inspect verification evidence (always audit-logged).
     * - Landlords and other tenants are NEVER allowed to access another user's raw identity documents.
     */
    @Transactional
    public DownloadedEvidence download(AuthenticatedUser actor, UUID documentId) {
        EvidenceDocument doc = repository.findById(documentId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVIDENCE_NOT_FOUND",
                        "Evidence document not found."));

        boolean isOwner = doc.getOwnerUserId().equals(actor.id());
        boolean isAuthorizedReviewer = actor.hasRole(UserRole.VERIFICATION_REVIEWER)
                || actor.hasRole(UserRole.ADMIN);

        if (!isOwner && !isAuthorizedReviewer) {
            auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                    "EVIDENCE_ACCESS_DENIED", "EvidenceDocument", documentId.toString(),
                    "{\"category\":\"" + doc.getCategory().name() + "\"}");
            throw new DomainException(HttpStatus.FORBIDDEN, "EVIDENCE_ACCESS_FORBIDDEN",
                    "You are not authorised to access this private verification document.");
        }

        if (!isOwner) {
            auditService.record(actor.id(), actor.email(), actor.roles().toString(),
                    "EVIDENCE_INSPECTED_BY_REVIEWER", "EvidenceDocument", documentId.toString(),
                    "{\"ownerUserId\":\"" + doc.getOwnerUserId() + "\",\"category\":\"" + doc.getCategory().name() + "\"}");
        }

        return new DownloadedEvidence(doc, storagePort.read(doc.getStorageKey()));
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) return "document";
        return original.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String sha256(byte[] content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
