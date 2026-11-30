package kz.campusride.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import kz.campusride.booking.BookingEvent;
import kz.campusride.trip.TripEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    private static final long TRIP = 10L;
    private static final long PASSENGER = 2L;
    private static final long DRIVER = 1L;

    @Mock
    private NotificationService notifications;
    @InjectMocks
    private NotificationEventListener listener;

    private static BookingEvent bookingEvent(BookingEvent.Type type) {
        return new BookingEvent(type, 100L, TRIP, PASSENGER, "Aigerim", DRIVER, false);
    }

    @Test
    void shouldNotifyDriver_aboutNewRequestAndCancellation() {
        listener.onBooking(bookingEvent(BookingEvent.Type.REQUESTED));
        listener.onBooking(bookingEvent(BookingEvent.Type.CANCELLED_BY_PASSENGER));

        verify(notifications).notify(DRIVER, NotificationType.BOOKING_REQUESTED, TRIP, "Aigerim");
        verify(notifications).notify(DRIVER, NotificationType.BOOKING_CANCELLED, TRIP, "Aigerim");
    }

    @Test
    void shouldNotifyPassenger_aboutDriverDecisionAndTripCancellation() {
        listener.onBooking(bookingEvent(BookingEvent.Type.CONFIRMED));
        listener.onBooking(bookingEvent(BookingEvent.Type.REJECTED));
        listener.onBooking(bookingEvent(BookingEvent.Type.CANCELLED_WITH_TRIP));

        verify(notifications).notify(PASSENGER, NotificationType.BOOKING_CONFIRMED, TRIP, null);
        verify(notifications).notify(PASSENGER, NotificationType.BOOKING_REJECTED, TRIP, null);
        verify(notifications).notify(PASSENGER, NotificationType.TRIP_CANCELLED, TRIP, null);
    }

    @Test
    void shouldAskEveryoneToRate_whenTripCompleted() {
        listener.onTrip(new TripEvent(TripEvent.Type.COMPLETED, TRIP, DRIVER, "Aidar", List.of(2L, 3L)));

        verify(notifications).notify(2L, NotificationType.TRIP_COMPLETED, TRIP, "Aidar");
        verify(notifications).notify(3L, NotificationType.TRIP_COMPLETED, TRIP, "Aidar");
        verify(notifications).notify(DRIVER, NotificationType.TRIP_COMPLETED, TRIP, null);
    }

    @Test
    void shouldNotDuplicateCancellationNotice_fromTripEvent() {
        listener.onTrip(new TripEvent(TripEvent.Type.CANCELLED, TRIP, DRIVER, "Aidar", List.of(2L)));

        verifyNoInteractions(notifications);
        verify(notifications, never()).notify(anyLong(), any(), anyLong(), isNull());
    }
}
