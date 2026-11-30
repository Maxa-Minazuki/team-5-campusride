package kz.campusride.booking;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripStatus;
import kz.campusride.user.User;

/**
 * Request and response bodies of the booking endpoints.
 */
public final class BookingDtos {

    private BookingDtos() {
    }

    /**
     * Seat request.
     *
     * @param seats number of seats, 1-4
     */
    public record CreateBookingRequest(@NotNull @Min(1) @Max(4) Integer seats) {
    }

    /**
     * Short trip info shown in "my bookings".
     *
     * @param id                 trip id
     * @param originAddress      start
     * @param destinationAddress destination
     * @param departureTime      departure
     * @param pricePerSeat       price per seat
     * @param status             trip status
     * @param driverName         driver name
     */
    public record TripSummary(Long id, String originAddress, String destinationAddress, Instant departureTime,
                              int pricePerSeat, TripStatus status, String driverName) {

        static TripSummary from(Trip trip) {
            return new TripSummary(trip.getId(), trip.getOriginAddress(), trip.getDestinationAddress(),
                    trip.getDepartureTime(), trip.getPricePerSeat(), trip.getStatus(),
                    trip.getDriver().getFullName());
        }
    }

    /**
     * Passenger info shown to the driver.
     *
     * @param id       user id
     * @param fullName name
     */
    public record PassengerSummary(Long id, String fullName) {

        static PassengerSummary from(User user) {
            return new PassengerSummary(user.getId(), user.getFullName());
        }
    }

    /**
     * Booking view. Either {@code trip} (passenger's list) or {@code passenger}
     * (driver's list) is filled.
     *
     * @param id        booking id
     * @param tripId    trip id
     * @param seats     reserved seats
     * @param status    status
     * @param createdAt creation time
     * @param trip      trip summary
     * @param passenger passenger summary
     */
    public record BookingResponse(Long id, Long tripId, int seats, BookingStatus status, Instant createdAt,
                                  TripSummary trip, PassengerSummary passenger) {

        public static BookingResponse basic(Booking b) {
            return new BookingResponse(b.getId(), b.getTrip().getId(), b.getSeats(), b.getStatus(),
                    b.getCreatedAt(), null, null);
        }

        public static BookingResponse forPassenger(Booking b) {
            return new BookingResponse(b.getId(), b.getTrip().getId(), b.getSeats(), b.getStatus(),
                    b.getCreatedAt(), TripSummary.from(b.getTrip()), null);
        }

        public static BookingResponse forDriver(Booking b) {
            return new BookingResponse(b.getId(), b.getTrip().getId(), b.getSeats(), b.getStatus(),
                    b.getCreatedAt(), null, PassengerSummary.from(b.getPassenger()));
        }
    }
}
