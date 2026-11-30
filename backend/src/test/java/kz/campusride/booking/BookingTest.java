package kz.campusride.booking;

import static kz.campusride.TestFixtures.booking;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import kz.campusride.common.ConflictException;
import kz.campusride.user.Role;
import org.junit.jupiter.api.Test;

class BookingTest {

    private Booking newBooking() {
        return booking(1, trip(1, user(1, Role.DRIVER), 3), user(2, Role.PASSENGER), 1);
    }

    @Test
    void shouldAllowCancel_ofPendingAndConfirmed() {
        Booking pending = newBooking();
        pending.cancel();
        Booking confirmed = newBooking();
        confirmed.confirm();
        confirmed.cancel();

        assertThat(pending.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(confirmed.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void shouldNotConfirmOrRejectTwice() {
        Booking booking = newBooking();
        booking.confirm();

        assertThatThrownBy(booking::confirm).isInstanceOf(ConflictException.class);
        assertThatThrownBy(booking::reject).isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldNotCancelRejectedBooking() {
        Booking booking = newBooking();
        booking.reject();

        assertThatThrownBy(booking::cancel).isInstanceOf(ConflictException.class);
        assertThat(BookingStatus.REJECTED.isActive()).isFalse();
    }
}
