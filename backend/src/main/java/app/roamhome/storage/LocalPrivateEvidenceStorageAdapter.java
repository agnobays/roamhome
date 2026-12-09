package app.roamhome.storage;

import app.roamhome.common.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Isolated local private evidence vault stored outside any public static directory.
 * Never exposed directly via HTTP; only served through authenticated, audited endpoints.
 */
@Component
public class LocalPrivateEvidenceStorageAdapter implements EvidenceStoragePort {

    private final Path rootDir;

    public LocalPrivateEvidenceStorageAdapter(
            @Value("${roamhome.storage.local-vault-dir:.roamhome-private-vault}") String vaultDir) {
        this.rootDir = Paths.get(vaultDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(String storageKey, byte[] content, String contentType) {
        try {
            Path target = resolveSafe(storageKey);
            Files.createDirectories(target.getParent());
            Files.write(target, content);
            return storageKey;
        } catch (IOException e) {
            throw new DomainException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_WRITE_FAILED",
                    "Failed to persist private evidence document.");
        }
    }

    @Override
    public byte[] read(String storageKey) {
        try {
            Path target = resolveSafe(storageKey);
            if (!Files.exists(target)) {
                throw new DomainException(HttpStatus.NOT_FOUND, "EVIDENCE_BLOB_MISSING",
                        "Evidence file could not be located in private vault.");
            }
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new DomainException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_READ_FAILED",
                    "Failed to read private evidence document.");
        }
    }

    private Path resolveSafe(String storageKey) {
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_STORAGE_KEY",
                    "Invalid storage path.");
        }
        return resolved;
    }
}
