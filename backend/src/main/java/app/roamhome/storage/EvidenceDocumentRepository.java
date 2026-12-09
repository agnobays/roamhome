package app.roamhome.storage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EvidenceDocumentRepository extends JpaRepository<EvidenceDocument, UUID> {
    List<EvidenceDocument> findByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId);
}
