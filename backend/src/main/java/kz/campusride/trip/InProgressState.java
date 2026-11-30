package kz.campusride.trip;

/**
 * Driver is on the way. Nobody can book or leave anymore; only completion is allowed.
 */
final class InProgressState implements TripState {

    @Override
    public TripStatus status() {
        return TripStatus.IN_PROGRESS;
    }

    @Override
    public boolean chatOpen() {
        return true;
    }

    @Override
    public void complete(Trip trip) {
        trip.changeStatus(TripStatus.COMPLETED);
    }
}
