package kz.campusride.trip;

import java.util.EnumMap;
import java.util.Map;

/**
 * Maps a persisted {@link TripStatus} to its stateless {@link TripState} object.
 * State objects hold no data, so one shared instance per status is enough.
 */
final class TripStates {

    private static final Map<TripStatus, TripState> STATES = new EnumMap<>(TripStatus.class);

    static {
        register(new OpenState());
        register(new FullState());
        register(new InProgressState());
        register(new CompletedState());
        register(new CancelledState());
    }

    private TripStates() {
    }

    static TripState of(TripStatus status) {
        return STATES.get(status);
    }

    private static void register(TripState state) {
        STATES.put(state.status(), state);
    }
}
