package kz.campusride.trip;

import kz.campusride.common.ConflictException;

/**
 * State pattern: each trip status is a separate class that decides which actions are
 * allowed and which status comes next. Without it every service method would need a
 * large switch over the status and an illegal transition (for example completing a
 * cancelled trip) could slip through.
 *
 * <p>By default every action is forbidden; concrete states override only what they allow.
 */
interface TripState {

    TripStatus status();

    default boolean acceptsBookings() {
        return false;
    }

    default boolean chatOpen() {
        return false;
    }

    /** Whether the driver may still confirm/reject requests and passengers may still leave. */
    default boolean bookingsEditable() {
        return false;
    }

    default void reserveSeats(Trip trip, int seats) {
        throw new ConflictException("TRIP_NOT_BOOKABLE", "Trip in status " + status() + " cannot be booked");
    }

    default void releaseSeats(Trip trip, int seats) {
        throw illegal("release seats of");
    }

    default void start(Trip trip) {
        throw illegal("start");
    }

    default void complete(Trip trip) {
        throw illegal("complete");
    }

    default void cancel(Trip trip) {
        throw illegal("cancel");
    }

    private ConflictException illegal(String action) {
        return new ConflictException("TRIP_ILLEGAL_TRANSITION",
                "Cannot " + action + " a trip in status " + status());
    }
}
