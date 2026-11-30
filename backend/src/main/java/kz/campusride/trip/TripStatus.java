package kz.campusride.trip;

/**
 * Persisted trip status. Behaviour for each value lives in the matching {@link TripState}.
 */
public enum TripStatus {
    OPEN,
    FULL,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}
