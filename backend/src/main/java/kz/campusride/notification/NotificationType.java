package kz.campusride.notification;

/**
 * Kinds of notifications. Texts are translated on the frontend (kk/ru).
 */
public enum NotificationType {
    BOOKING_REQUESTED,
    BOOKING_CONFIRMED,
    BOOKING_REJECTED,
    BOOKING_CANCELLED,
    TRIP_STARTED,
    TRIP_COMPLETED,
    TRIP_CANCELLED,
    COMPLAINT_FILED
}
