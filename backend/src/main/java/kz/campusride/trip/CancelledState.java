package kz.campusride.trip;

/**
 * Final state. Every action is forbidden; the chat becomes read-only.
 */
final class CancelledState implements TripState {

    @Override
    public TripStatus status() {
        return TripStatus.CANCELLED;
    }
}
