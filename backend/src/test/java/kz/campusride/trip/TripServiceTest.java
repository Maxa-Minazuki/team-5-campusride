package kz.campusride.trip;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import kz.campusride.common.ApiException;
import kz.campusride.rating.RatingRepository;
import kz.campusride.user.Role;
import kz.campusride.user.UserService;
import kz.campusride.vehicle.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private UserService userService;
    @Mock
    private TripBookings bookings;
    @Mock
    private TripMapper mapper;
    @Mock
    private ApplicationEventPublisher events;

    private Trip trip;

    @BeforeEach
    void setUp() {
        trip = trip(10, user(1, Role.DRIVER), 3);
        when(tripRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(trip));
        lenient().when(bookings.confirmedPassengerIds(10L)).thenReturn(List.of(2L));
    }

    private TripService serviceAt(Instant now) {
        return new TripService(tripRepository, vehicleRepository, ratingRepository, userService, bookings, mapper,
                events, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static String codeOf(Runnable action) {
        try {
            action.run();
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    @Test
    void shouldNotStart_earlierThanOneHourBeforeDeparture() {
        TripService service = serviceAt(trip.getDepartureTime().minus(Duration.ofMinutes(61)));

        assertThat(codeOf(() -> service.start(10L, 1L))).isEqualTo("TOO_EARLY_TO_START");
        assertThat(trip.getStatus()).isEqualTo(TripStatus.OPEN);
    }

    @Test
    void shouldRejectPendingRequestsBeforeStarting() {
        TripService service = serviceAt(trip.getDepartureTime().minus(Duration.ofMinutes(30)));

        service.start(10L, 1L);

        InOrder order = inOrder(bookings, events);
        order.verify(bookings).rejectPending(trip);
        order.verify(events).publishEvent(argThat((Object e) ->
                e instanceof TripEvent te && te.type() == TripEvent.Type.STARTED));
        assertThat(trip.getStatus()).isEqualTo(TripStatus.IN_PROGRESS);
    }

    @Test
    void shouldForbidLifecycleActions_byAnotherUser() {
        TripService service = serviceAt(NOW);

        assertThat(codeOf(() -> service.cancel(10L, 99L))).isEqualTo("NOT_TRIP_DRIVER");
        verify(bookings, never()).cancelAllActive(any());
    }

    @Test
    void shouldCancelAllBookingsAndNotifyPassengers_whenTripCancelled() {
        TripService service = serviceAt(NOW);

        service.cancel(10L, 1L);

        assertThat(trip.getStatus()).isEqualTo(TripStatus.CANCELLED);
        verify(bookings).cancelAllActive(trip);
        verify(events).publishEvent(argThat((Object e) ->
                e instanceof TripEvent te && te.type() == TripEvent.Type.CANCELLED && te.passengerIds().equals(List.of(2L))));
    }

    @Test
    void shouldCompleteOnlyTripInProgress() {
        TripService service = serviceAt(NOW);

        assertThat(codeOf(() -> service.complete(10L, 1L))).isEqualTo("TRIP_ILLEGAL_TRANSITION");
        trip.start();
        service.complete(10L, 1L);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.COMPLETED);
    }
}
