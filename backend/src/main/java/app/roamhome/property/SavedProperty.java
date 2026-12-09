package app.roamhome.property;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "saved_properties")
public class SavedProperty {

    @Embeddable
    public static class Id implements Serializable {
        @Column(name = "user_id", nullable = false)
        private UUID userId;

        @Column(name = "property_id", nullable = false)
        private UUID propertyId;

        protected Id() {}

        public Id(UUID userId, UUID propertyId) {
            this.userId = userId;
            this.propertyId = propertyId;
        }

        public UUID getUserId() { return userId; }
        public UUID getPropertyId() { return propertyId; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Id other)) return false;
            return Objects.equals(userId, other.userId) && Objects.equals(propertyId, other.propertyId);
        }

        @Override
        public int hashCode() { return Objects.hash(userId, propertyId); }
    }

    @EmbeddedId
    private Id id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SavedProperty() {}

    public SavedProperty(UUID userId, UUID propertyId) {
        this.id = new Id(userId, propertyId);
        this.createdAt = Instant.now();
    }

    public Id getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
}
