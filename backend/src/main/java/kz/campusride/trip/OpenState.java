package kz.campusride.trip;

import kz.campusride.common.ConflictException;

/**
 * Trip is published and has free seats. Booking the last seat moves it to FULL.
 */
final class OpenState implements TripState {

    @Override
    public TripStatus status() {
        return TripStatus.OPEN;
    }

    @Override
    public boolean acceptsBookings() {
        return true;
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
        if (seats > trip.getAvailableSeats()) {
            throw new ConflictException("NOT_ENOUGH_SEATS",
                    "Only " + trip.getAvailableSeats() + " seat(s) left");
        }
        trip.changeAvailableSeats(-seats);
        if (trip.getAvailableSeats() == 0) {
            trip.changeStatus(TripStatus.FULL);
        }
    }

    @Override
    public void releaseSeats(Trip trip, int seats) {
        trip.changeAvailableSeats(seats);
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
