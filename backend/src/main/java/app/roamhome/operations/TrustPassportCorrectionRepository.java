package app.roamhome.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TrustPassportCorrectionRepository extends JpaRepository<TrustPassportCorrection, UUID> {
    List<TrustPassportCorrection> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);
}
