package kz.campusride.trip;

import kz.campusride.common.ConflictException;

/**
 * All seats are taken. The trip is hidden from search; a released seat reopens it.
 */
final class FullState implements TripState {

    @Override
    public TripStatus status() {
        return TripStatus.FULL;
    }

    @Override
    public boolean chatOpen() {
        return true;
    }

    @Override
    public boolean bookingsEditable() {
        return true;
    }

    @Override
    public void reserveSeats(Trip trip, int seats) {
        throw new ConflictException("TRIP_FULL", "No free seats left in this trip");
    }

    @Override
    public void releaseSeats(Trip trip, int seats) {
        trip.changeAvailableSeats(seats);
        trip.changeStatus(TripStatus.OPEN);
    }

    @Override
    public void start(Trip trip) {
        trip.changeStatus(TripStatus.IN_PROGRESS);
    }

    @Override
    public void cancel(Trip trip) {
        trip.changeStatus(TripStatus.CANCELLED);
    }
}
