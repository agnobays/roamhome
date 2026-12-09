package app.roamhome.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "reviewer_id", nullable = false)
    private UUID reviewerId;

    @Column(name = "reviewee_id", nullable = false)
    private UUID revieweeId;

    @Column(name = "review_direction", nullable = false, length = 30)
    private String reviewDirection; // TENANT_TO_PROPERTY or LANDLORD_TO_TENANT

    @Column(name = "overall_rating", nullable = false)
    private int overallRating;

    @Column(name = "ratings_breakdown_json", nullable = false, columnDefinition = "TEXT")
    private String ratingsBreakdownJson = "{}";

    @Column(nullable = false, columnDefinition = "TEXT")
    private String comment;

    @Column(name = "public_response", columnDefinition = "TEXT")
    private String publicResponse;

    @Column(name = "moderation_status", nullable = false, length = 24)
    private String moderationStatus = "PUBLISHED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Review() {}

    public Review(UUID id, UUID bookingId, UUID propertyId, UUID reviewerId, UUID revieweeId,
                  String reviewDirection, int overallRating, String ratingsBreakdownJson, String comment) {
        this.id = id;
        this.bookingId = bookingId;
        this.propertyId = propertyId;
        this.reviewerId = reviewerId;
        this.revieweeId = revieweeId;
        this.reviewDirection = reviewDirection;
        this.overallRating = overallRating;
        this.ratingsBreakdownJson = ratingsBreakdownJson != null ? ratingsBreakdownJson : "{}";
        this.comment = comment;
        this.moderationStatus = "PUBLISHED";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public UUID getPropertyId() { return propertyId; }
    public UUID getReviewerId() { return reviewerId; }
    public UUID getRevieweeId() { return revieweeId; }
    public String getReviewDirection() { return reviewDirection; }
    public int getOverallRating() { return overallRating; }
    public String getRatingsBreakdownJson() { return ratingsBreakdownJson; }
    public String getComment() { return comment; }
    public String getPublicResponse() { return publicResponse; }
    public String getModerationStatus() { return moderationStatus; }
    public Instant getCreatedAt() { return createdAt; }

    public void setPublicResponse(String publicResponse) { this.publicResponse = publicResponse; }
    public void setModerationStatus(String moderationStatus) { this.moderationStatus = moderationStatus; }
}
