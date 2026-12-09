package app.roamhome.storage;

/**
 * Port interface for private encrypted evidence storage.
 * Local dev uses LocalPrivateEvidenceStorageAdapter; production plugs in AWS S3 (af-south-1) or MinIO/R2.
 */
public interface EvidenceStoragePort {
    String store(String storageKey, byte[] content, String contentType);
    byte[] read(String storageKey);
}
