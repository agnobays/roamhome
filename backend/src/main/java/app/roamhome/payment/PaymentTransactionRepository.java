package app.roamhome.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {
    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);
    Optional<PaymentTransaction> findByProviderReference(String providerReference);
    List<PaymentTransaction> findByPayerUserIdOrderByCreatedAtDesc(UUID payerUserId);
}
