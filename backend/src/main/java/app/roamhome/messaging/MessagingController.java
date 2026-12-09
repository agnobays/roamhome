package app.roamhome.messaging;

import app.roamhome.booking.Booking;
import app.roamhome.booking.BookingRepository;
import app.roamhome.common.DomainException;
import app.roamhome.identity.UserRole;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import app.roamhome.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
public class MessagingController {

    private final BookingMessageRepository messageRepo;
    private final BookingRepository bookingRepo;
    private final PropertyRepository propertyRepo;

    public MessagingController(BookingMessageRepository messageRepo,
                               BookingRepository bookingRepo,
                               PropertyRepository propertyRepo) {
        this.messageRepo = messageRepo;
        this.bookingRepo = bookingRepo;
        this.propertyRepo = propertyRepo;
    }

    public record SendMessageRequest(@NotBlank String body) {}

    @GetMapping("/booking/{bookingId}")
    public List<BookingMessage> listMessages(@PathVariable UUID bookingId,
                                             @AuthenticationPrincipal AuthenticatedUser user) {
        verifyParticipant(bookingId, user);
        return messageRepo.findByBookingIdOrderByCreatedAtAsc(bookingId);
    }

    @PostMapping("/booking/{bookingId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingMessage sendMessage(@PathVariable UUID bookingId,
                                      @AuthenticationPrincipal AuthenticatedUser user,
                                      @Valid @RequestBody SendMessageRequest req) {
        Booking booking = verifyParticipant(bookingId, user);
        BookingMessage msg = new BookingMessage(
                UUID.randomUUID(), bookingId, booking.getPropertyId(),
                user.id(), user.fullName(), req.body().trim()
        );
        return messageRepo.save(msg);
    }

    private Booking verifyParticipant(UUID bookingId, AuthenticatedUser user) {
        Booking booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found."));
        Property prop = propertyRepo.findById(booking.getPropertyId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND", "Property not found."));
        boolean allowed = user.hasRole(UserRole.ADMIN)
                || user.hasRole(UserRole.SUPPORT_OPS)
                || booking.getTenantId().equals(user.id())
                || prop.getLandlordId().equals(user.id());
        if (!allowed) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorised to view messages.");
        }
        return booking;
    }
}
