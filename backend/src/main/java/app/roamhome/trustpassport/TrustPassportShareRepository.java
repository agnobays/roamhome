package app.roamhome.trustpassport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TrustPassportShareRepository extends JpaRepository<TrustPassportShare, UUID> {
    List<TrustPassportShare> findByTenantIdOrderByGrantedAtDesc(UUID tenantId);
}
