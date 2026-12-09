package app.roamhome.booking;

import app.roamhome.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    public record CreateBookingRequest(
            @NotNull UUID propertyId,
            @NotNull LocalDate checkInDate,
            @NotNull LocalDate checkOutDate,
            @Min(1) int guestsCount,
            String tenantNote
    ) {}

    public record DecisionRequest(
            @NotBlank String decision, // ACCEPT, DECLINE, REQUEST_INFO, PROPOSE_ALTERNATIVE_DATES
            String note,
            LocalDate proposedCheckInDate,
            LocalDate proposedCheckOutDate
    ) {}

    public record CancelRequest(String reason) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public Booking create(@AuthenticationPrincipal AuthenticatedUser user,
                          @Valid @RequestBody CreateBookingRequest req) {
        return bookingService.createRequest(
                user, req.propertyId(), req.checkInDate(), req.checkOutDate(),
                req.guestsCount(), req.tenantNote());
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public List<Booking> mine(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.listForTenant(user.id());
    }

    @GetMapping("/landlord")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public List<Booking> forLandlord(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.listForLandlord(user.id());
    }

    @GetMapping("/{id}")
    public Booking getById(@PathVariable UUID id,
                           @AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.getForParticipant(user, id);
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('LANDLORD','ADMIN')")
    public Booking decide(@PathVariable UUID id,
                          @AuthenticationPrincipal AuthenticatedUser user,
                          @Valid @RequestBody DecisionRequest req) {
        return bookingService.landlordDecision(
                user, id, req.decision(), req.note(), req.proposedCheckInDate(), req.proposedCheckOutDate());
    }

    @PostMapping("/{id}/confirm-payment")
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public Booking confirmPayment(@PathVariable UUID id,
                                  @AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.confirmPayment(user, id);
    }

    @PostMapping("/{id}/check-in")
    public Booking checkIn(@PathVariable UUID id,
                           @AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.confirmCheckIn(user, id);
    }

    @PostMapping("/{id}/check-out")
    public Booking checkOut(@PathVariable UUID id,
                            @AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.confirmCheckOut(user, id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('TENANT','ADMIN')")
    public Booking cancel(@PathVariable UUID id,
                          @AuthenticationPrincipal AuthenticatedUser user,
                          @RequestBody(required = false) CancelRequest req) {
        return bookingService.cancel(user, id, req != null ? req.reason() : null);
    }
}
