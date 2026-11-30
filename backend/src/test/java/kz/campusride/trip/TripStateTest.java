package kz.campusride.trip;

import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import kz.campusride.common.ApiException;
import kz.campusride.common.ConflictException;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("State pattern: trip lifecycle")
class TripStateTest {

    private User driver;

    @BeforeEach
    void setUp() {
        driver = user(1, Role.DRIVER);
    }

    @Test
    void shouldDecreaseSeats_whenSeatsReservedInOpenTrip() {
        Trip trip = trip(1, driver, 3);

        trip.reserveSeats(2);

        assertThat(trip.getAvailableSeats()).isEqualTo(1);
        assertThat(trip.getStatus()).isEqualTo(TripStatus.OPEN);
    }

    @Test
    void shouldBecomeFull_whenLastSeatReserved() {
        Trip trip = trip(1, driver, 2);

        trip.reserveSeats(2);

        assertThat(trip.getStatus()).isEqualTo(TripStatus.FULL);
        assertThat(trip.getAvailableSeats()).isZero();
        assertThat(trip.acceptsBookings()).isFalse();
    }

    @Test
    void shouldRejectReservation_whenRequestedMoreSeatsThanAvailable() {
        Trip trip = trip(1, driver, 2);

        assertThatThrownBy(() -> trip.reserveSeats(3))
                .isInstanceOf(ConflictException.class)
                .extracting(ex -> ((ApiException) ex).getCode()).isEqualTo("NOT_ENOUGH_SEATS");
        assertThat(trip.getAvailableSeats()).isEqualTo(2);
    }

    @Test
    void shouldRejectReservation_whenTripIsFull() {
        Trip trip = trip(1, driver, 1);
        trip.reserveSeats(1);

        assertThatThrownBy(() -> trip.reserveSeats(1))
                .extracting(ex -> ((ApiException) ex).getCode()).isEqualTo("TRIP_FULL");
    }

    @Test
    void shouldReopen_whenSeatReleasedFromFullTrip() {
        Trip trip = trip(1, driver, 2);
        trip.reserveSeats(2);

        trip.releaseSeats(1);

        assertThat(trip.getStatus()).isEqualTo(TripStatus.OPEN);
        assertThat(trip.getAvailableSeats()).isEqualTo(1);
    }

    @Test
    void shouldGoThroughHappyPath_openToInProgressToCompleted() {
        Trip trip = trip(1, driver, 3);

        trip.start();
        assertThat(trip.getStatus()).isEqualTo(TripStatus.IN_PROGRESS);
        trip.complete();

        assertThat(trip.getStatus()).isEqualTo(TripStatus.COMPLETED);
    }

    @Test
    void shouldStartFullTrip() {
        Trip trip = trip(1, driver, 1);
        trip.reserveSeats(1);

        trip.start();

        assertThat(trip.getStatus()).isEqualTo(TripStatus.IN_PROGRESS);
    }

    @Test
    void shouldNotCompleteOpenTrip() {
        Trip trip = trip(1, driver, 3);

        assertThatThrownBy(trip::complete)
                .extracting(ex -> ((ApiException) ex).getCode()).isEqualTo("TRIP_ILLEGAL_TRANSITION");
    }

    @Test
    void shouldNotCancelTripInProgress() {
        Trip trip = trip(1, driver, 3);
        trip.start();

        assertThatThrownBy(trip::cancel).isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldNotReleaseSeats_whenTripInProgress() {
        Trip trip = trip(1, driver, 3);
        trip.reserveSeats(1);
        trip.start();

        assertThatThrownBy(() -> trip.releaseSeats(1)).isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldForbidEverything_whenTripCancelled() {
        Trip trip = trip(1, driver, 3);
        trip.cancel();

        assertThat(trip.getStatus()).isEqualTo(TripStatus.CANCELLED);
        assertThatThrownBy(() -> trip.reserveSeats(1)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(trip::start).isInstanceOf(ConflictException.class);
        assertThatThrownBy(trip::cancel).isInstanceOf(ConflictException.class);
        assertThat(trip.isChatOpen()).isFalse();
    }

    @Test
    void shouldCloseChatAndBookings_whenTripCompleted() {
        Trip trip = trip(1, driver, 3);
        trip.start();
        trip.complete();

        assertThat(trip.isChatOpen()).isFalse();
        assertThat(trip.areBookingsEditable()).isFalse();
        assertThatThrownBy(trip::complete).isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldKeepChatOpenButFreezeBookings_whenTripInProgress() {
        Trip trip = trip(1, driver, 3);
        trip.start();

        assertThat(trip.isChatOpen()).isTrue();
        assertThat(trip.areBookingsEditable()).isFalse();
        assertThat(trip.acceptsBookings()).isFalse();
    }
}
