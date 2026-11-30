package kz.campusride.trip;

import java.util.List;

/**
 * Domain event published when a trip changes status (Observer pattern).
 *
 * @param type         what happened
 * @param tripId       trip id
 * @param driverId     driver id
 * @param driverName   driver display name
 * @param passengerIds confirmed passengers at the moment of the change
 */
public record TripEvent(Type type, Long tripId, Long driverId, String driverName, List<Long> passengerIds) {

    /**
     * Kinds of trip changes.
     */
    public enum Type {
        STARTED,
        COMPLETED,
        CANCELLED
    }

    public TripEvent {
        passengerIds = List.copyOf(passengerIds);
    }
}
