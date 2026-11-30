package kz.campusride.booking;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.booking;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import kz.campusride.common.ApiException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripRepository;
import kz.campusride.trip.TripStatus;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private UserService userService;
    @Mock
    private ApplicationEventPublisher events;

    private BookingService service;
    private User driver;
    private User passenger;
    private Trip trip;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, tripRepository, userService, events,
                Clock.fixed(NOW, ZoneOffset.UTC));
        driver = user(1, Role.DRIVER);
        passenger = user(2, Role.PASSENGER);
        trip = trip(10, driver, 3);
    }

    private static String codeOf(Runnable action) {
        try {
            action.run();
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    private void tripLocked() {
        when(tripRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(trip));
    }

    private Booking existingBooking() {
        Booking booking = booking(100, trip, passenger, 1);
        when(bookingRepository.findTripIdById(100L)).thenReturn(Optional.of(10L));
        lenient().when(bookingRepository.findWithPassengerById(100L)).thenReturn(Optional.of(booking));
        tripLocked();
        return booking;
    }

    @Test
    void shouldReserveSeatsAndPublishEvent_whenBookingCreated() {
        when(userService.require(2L)).thenReturn(passenger);
        tripLocked();
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking booking = service.create(10L, 2L, 2);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(trip.getAvailableSeats()).isEqualTo(1);
        verify(events).publishEvent(argThat((Object e) ->
                e instanceof BookingEvent be && be.type() == BookingEvent.Type.REQUESTED));
    }

    @Test
    void shouldRejectBookingOfOwnTrip() {
        when(userService.require(1L)).thenReturn(driver);
        tripLocked();

        assertThat(codeOf(() -> service.create(10L, 1L, 1))).isEqualTo("OWN_TRIP");
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void shouldRejectBooking_whenTripAlreadyDeparted() {
        // The builder refuses past departures, so the clock of the service is moved past the departure instead.
        service = new BookingService(bookingRepository, tripRepository, userService, events,
                Clock.fixed(trip.getDepartureTime().plus(Duration.ofMinutes(1)), ZoneOffset.UTC));
        when(userService.require(2L)).thenReturn(passenger);
        tripLocked();

        assertThat(codeOf(() -> service.create(10L, 2L, 1))).isEqualTo("TRIP_DEPARTED");
        assertThat(trip.getAvailableSeats()).isEqualTo(3);
    }

    @Test
    void shouldRejectSecondActiveBookingOfSamePassenger() {
        when(userService.require(2L)).thenReturn(passenger);
        tripLocked();
        when(bookingRepository.existsByTripIdAndPassengerIdAndStatusIn(eq(10L), eq(2L), anyCollection()))
                .thenReturn(true);

        assertThat(codeOf(() -> service.create(10L, 2L, 1))).isEqualTo("ALREADY_BOOKED");
        assertThat(trip.getAvailableSeats()).isEqualTo(3);
    }

    @Test
    void shouldReturn404_whenTripDoesNotExist() {
        when(userService.require(2L)).thenReturn(passenger);
        when(tripRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(99L, 2L, 1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldConfirmPendingBooking_whenCalledByDriver() {
        Booking booking = existingBooking();

        service.confirm(100L, 1L);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(events).publishEvent(any(BookingEvent.class));
    }

    @Test
    void shouldForbidConfirmation_byAnotherDriver() {
        existingBooking();

        assertThatThrownBy(() -> service.confirm(100L, 3L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void shouldReleaseSeats_whenDriverRejects() {
        Booking booking = existingBooking();

        service.reject(100L, 1L);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(trip.getAvailableSeats()).isEqualTo(3);
    }

    @Test
    void shouldReleaseSeatsAndReopenTrip_whenPassengerCancelsInFullTrip() {
        Trip small = trip(10, driver, 1);
        trip = small;
        Booking booking = existingBooking();
        assertThat(trip.getStatus()).isEqualTo(TripStatus.FULL);

        service.cancel(100L, 2L);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.OPEN);
        assertThat(trip.getAvailableSeats()).isEqualTo(1);
    }

    @Test
    void shouldForbidCancelling_someoneElsesBooking() {
        existingBooking();

        assertThat(codeOf(() -> service.cancel(100L, 3L))).isEqualTo("NOT_BOOKING_OWNER");
    }

    @Test
    void shouldForbidCancelling_afterTripStarted() {
        Booking booking = existingBooking();
        booking.confirm();
        trip.start();

        assertThat(codeOf(() -> service.cancel(100L, 2L))).isEqualTo("TRIP_NOT_EDITABLE");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void shouldRejectPendingAndReturnSeats_whenTripIsAboutToStart() {
        Booking pending = booking(101, trip, passenger, 2);
        when(bookingRepository.findByTripIdAndStatusIn(eq(10L), anyCollection())).thenReturn(List.of(pending));

        service.rejectPending(trip);

        assertThat(pending.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(trip.getAvailableSeats()).isEqualTo(3);
    }
}
