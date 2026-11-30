package kz.campusride.trip;

import java.util.List;
import java.util.Optional;

/**
 * Port through which the trip module talks to bookings (Dependency Inversion): the trip
 * module owns this abstraction and the booking module implements it, so there is no
 * compile-time dependency from trips to bookings.
 */
public interface TripBookings {

    /**
     * Rejects all pending requests and returns their seats. Called before the trip starts.
     *
     * @param trip locked trip
     */
    void rejectPending(Trip trip);

    /**
     * Cancels every active booking of a trip that has just been cancelled.
     *
     * @param trip locked, already cancelled trip
     */
    void cancelAllActive(Trip trip);

    List<Long> confirmedPassengerIds(Long tripId);

    boolean isConfirmedPassenger(Long tripId, Long userId);

    Optional<ViewerBooking> activeBookingOf(Long tripId, Long userId);

    /**
     * Active booking of the viewer shown on the trip page.
     *
     * @param id     booking id
     * @param status booking status
     * @param seats  reserved seats
     */
    record ViewerBooking(Long id, String status, int seats) {
    }
}
