package kz.campusride.booking;

/**
 * Booking lifecycle: PENDING -&gt; CONFIRMED | REJECTED | CANCELLED, CONFIRMED -&gt; CANCELLED.
 * A pending booking already holds its seats so two passengers can never get the same seat.
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED;

    public boolean isActive() {
        return this == PENDING || this == CONFIRMED;
    }
}
