package kz.campusride.notification;

import kz.campusride.booking.BookingEvent;
import kz.campusride.complaint.ComplaintEvent;
import kz.campusride.trip.TripEvent;
import kz.campusride.user.Role;
import kz.campusride.user.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Observer: decides who is notified about booking and trip events. Adding a new channel
 * (e-mail, Telegram) means adding another listener; publishers stay unchanged.
 */
@Component
public class NotificationEventListener {

    private final NotificationService notifications;
    private final UserRepository userRepository;

    public NotificationEventListener(NotificationService notifications, UserRepository userRepository) {
        this.notifications = notifications;
        this.userRepository = userRepository;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onBooking(BookingEvent event) {
        switch (event.type()) {
            case REQUESTED -> notifications.notify(event.driverId(), NotificationType.BOOKING_REQUESTED,
                    event.tripId(), event.passengerName());
            case CONFIRMED -> notifications.notify(event.passengerId(), NotificationType.BOOKING_CONFIRMED,
                    event.tripId(), null);
            case REJECTED -> notifications.notify(event.passengerId(), NotificationType.BOOKING_REJECTED,
                    event.tripId(), null);
            case CANCELLED_BY_PASSENGER -> notifications.notify(event.driverId(), NotificationType.BOOKING_CANCELLED,
                    event.tripId(), event.passengerName());
            // Pending and confirmed passengers both learn that the trip they asked for is cancelled.
            case CANCELLED_WITH_TRIP -> notifications.notify(event.passengerId(), NotificationType.TRIP_CANCELLED,
                    event.tripId(), null);
        }
    }

    /** Every active administrator learns about a new complaint. */
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onComplaint(ComplaintEvent event) {
        userRepository.findActiveIdsByRole(Role.ADMIN).forEach(adminId ->
                notifications.notify(adminId, NotificationType.COMPLAINT_FILED, event.tripId(), event.reportedName()));
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onTrip(TripEvent event) {
        switch (event.type()) {
            case STARTED -> event.passengerIds().forEach(id ->
                    notifications.notify(id, NotificationType.TRIP_STARTED, event.tripId(), event.driverName()));
            case COMPLETED -> {
                event.passengerIds().forEach(id ->
                        notifications.notify(id, NotificationType.TRIP_COMPLETED, event.tripId(), event.driverName()));
                notifications.notify(event.driverId(), NotificationType.TRIP_COMPLETED, event.tripId(), null);
            }
            // Cancellation is announced per booking in onBooking, so pending requests are covered too.
            case CANCELLED -> { }
        }
    }
}
