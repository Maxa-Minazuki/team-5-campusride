package kz.campusride.booking;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import kz.campusride.booking.BookingDtos.BookingResponse;
import kz.campusride.booking.BookingDtos.CreateBookingRequest;
import kz.campusride.common.PageResponse;
import kz.campusride.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Booking endpoints.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Bookings", description = "Seat requests and driver decisions")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/trips/{tripId}/bookings")
    @PreAuthorize("hasAnyRole('PASSENGER', 'DRIVER')")
    @Operation(summary = "Request seats in a trip (seats are held while the request is pending)")
    public ResponseEntity<BookingResponse> create(@AuthenticationPrincipal AuthUser user,
                                                  @PathVariable Long tripId,
                                                  @Valid @RequestBody CreateBookingRequest request) {
        Booking booking = bookingService.create(tripId, user.id(), request.seats());
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + booking.getId()))
                .body(BookingResponse.basic(booking));
    }

    @GetMapping("/bookings/my")
    @Operation(summary = "Bookings of the current user")
    public PageResponse<BookingResponse> my(@AuthenticationPrincipal AuthUser user,
                                            @ParameterObject Pageable pageable) {
        return PageResponse.from(bookingService.myBookings(user.id(), pageable), BookingResponse::forPassenger);
    }

    @GetMapping("/trips/{tripId}/bookings")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "All booking requests of a trip (driver only)")
    public List<BookingResponse> ofTrip(@AuthenticationPrincipal AuthUser user, @PathVariable Long tripId) {
        return bookingService.bookingsOfTrip(tripId, user.id()).stream().map(BookingResponse::forDriver).toList();
    }

    @PostMapping("/bookings/{id}/confirm")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Driver confirms a pending request")
    public BookingResponse confirm(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return BookingResponse.basic(bookingService.confirm(id, user.id()));
    }

    @PostMapping("/bookings/{id}/reject")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Driver rejects a pending request; seats are released")
    public BookingResponse reject(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return BookingResponse.basic(bookingService.reject(id, user.id()));
    }

    @PostMapping("/bookings/{id}/cancel")
    @Operation(summary = "Passenger cancels own booking before the trip starts; seats are released")
    public BookingResponse cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return BookingResponse.basic(bookingService.cancel(id, user.id()));
    }
}
