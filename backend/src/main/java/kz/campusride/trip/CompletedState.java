package kz.campusride.trip;

/**
 * Final state. Participants can only rate each other; the chat becomes read-only.
 */
final class CompletedState implements TripState {

    @Override
    public TripStatus status() {
        return TripStatus.COMPLETED;
    }
}
