package kz.campusride.booking;

/**
 * Domain event published whenever a booking changes (Observer pattern). The booking
 * module does not know who reacts: notifications and the trip chat subscribe to it.
 *
 * @param type           what happened
 * @param bookingId      booking id
 * @param tripId         trip id
 * @param passengerId    passenger id
 * @param passengerName  passenger display name
 * @param driverId       driver id
 * @param wasConfirmed   true if the booking was confirmed before this change
 */
public record BookingEvent(
        Type type,
        Long bookingId,
        Long tripId,
        Long passengerId,
        String passengerName,
        Long driverId,
        boolean wasConfirmed) {

    /**
     * Kinds of booking changes.
     */
    public enum Type {
        REQUESTED,
        CONFIRMED,
        REJECTED,
        CANCELLED_BY_PASSENGER,
        CANCELLED_WITH_TRIP
    }

    public static BookingEvent of(Type type, Booking booking, boolean wasConfirmed) {
        return new BookingEvent(type, booking.getId(), booking.getTrip().getId(),
                booking.getPassenger().getId(), booking.getPassenger().getFullName(),
                booking.getTrip().getDriver().getId(), wasConfirmed);
    }
}
