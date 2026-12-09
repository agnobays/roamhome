package app.roamhome.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PspWebhookEventRepository extends JpaRepository<PspWebhookEvent, UUID> {
    boolean existsByProviderEventId(String providerEventId);
}
