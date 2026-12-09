package app.roamhome.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserMfaSecretRepository extends JpaRepository<UserMfaSecret, UUID> {
}
