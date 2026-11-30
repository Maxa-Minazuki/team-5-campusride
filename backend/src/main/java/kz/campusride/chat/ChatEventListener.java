package kz.campusride.chat;

import kz.campusride.booking.BookingEvent;
import kz.campusride.chat.ChatMediator.SystemNotice;
import kz.campusride.trip.TripEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Observer: turns booking and trip events into system notices in the trip chat.
 * Runs after the business transaction commits, in its own transaction.
 */
@Component
public class ChatEventListener {

    private final ChatMediator mediator;

    public ChatEventListener(ChatMediator mediator) {
        this.mediator = mediator;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onBooking(BookingEvent event) {
        if (event.type() == BookingEvent.Type.CONFIRMED) {
            mediator.announce(event.tripId(), SystemNotice.PASSENGER_JOINED, event.passengerName());
        } else if (event.type() == BookingEvent.Type.CANCELLED_BY_PASSENGER && event.wasConfirmed()) {
            mediator.announce(event.tripId(), SystemNotice.PASSENGER_LEFT, event.passengerName());
        }
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onTrip(TripEvent event) {
        SystemNotice notice = switch (event.type()) {
            case STARTED -> SystemNotice.TRIP_STARTED;
            case COMPLETED -> SystemNotice.TRIP_COMPLETED;
            case CANCELLED -> SystemNotice.TRIP_CANCELLED;
        };
        mediator.announce(event.tripId(), notice, event.driverName());
    }
}
