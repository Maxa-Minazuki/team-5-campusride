package kz.campusride.trip;

import java.time.Duration;
import java.time.Instant;
import kz.campusride.common.BadRequestException;
import kz.campusride.geo.GeoPoint;
import kz.campusride.user.User;
import kz.campusride.vehicle.Vehicle;

/**
 * Builder pattern: a trip has many parameters, some optional (notes), and several
 * cross-field rules (seats must fit the vehicle, origin differs from destination,
 * departure is in the allowed window). A 13-argument constructor would be unreadable
 * and could not guarantee that a half-filled trip never reaches the database;
 * {@link #build()} validates everything in one place.
 */
public final class TripBuilder {

    static final int MAX_SEATS = 8;
    static final int MAX_PRICE = 100_000;
    static final double MIN_ROUTE_METERS = 300;
    static final Duration MIN_LEAD_TIME = Duration.ofMinutes(10);
    static final Duration MAX_LEAD_TIME = Duration.ofDays(30);

    User driver;
    Vehicle vehicle;
    String originAddress;
    GeoPoint origin;
    String destinationAddress;
    GeoPoint destination;
    Instant departureTime;
    int seats;
    int pricePerSeat;
    String notes;
    Instant createdAt;

    TripBuilder() {
    }

    public TripBuilder driver(User value) {
        this.driver = value;
        return this;
    }

    public TripBuilder vehicle(Vehicle value) {
        this.vehicle = value;
        return this;
    }

    public TripBuilder from(String address, GeoPoint point) {
        this.originAddress = address;
        this.origin = point;
        return this;
    }

    public TripBuilder to(String address, GeoPoint point) {
        this.destinationAddress = address;
        this.destination = point;
        return this;
    }

    public TripBuilder departureTime(Instant value) {
        this.departureTime = value;
        return this;
    }

    public TripBuilder seats(int value) {
        this.seats = value;
        return this;
    }

    public TripBuilder pricePerSeat(int value) {
        this.pricePerSeat = value;
        return this;
    }

    public TripBuilder notes(String value) {
        this.notes = value == null || value.isBlank() ? null : value.strip();
        return this;
    }

    /**
     * Moment of creation; departure time is validated relative to it.
     *
     * @param value current time from the application clock
     * @return this builder
     */
    public TripBuilder createdAt(Instant value) {
        this.createdAt = value;
        return this;
    }

    public Trip build() {
        validateParticipants();
        validateRoute();
        validateSchedule();
        validateSeatsAndPrice();
        Trip trip = new Trip();
        trip.init(this);
        return trip;
    }

    private void validateParticipants() {
        require(driver != null && vehicle != null, "TRIP_INCOMPLETE", "Driver and vehicle are required");
        require(driver.isDriver(), "NOT_A_DRIVER", "Only drivers can publish trips");
        require(vehicle.isOwnedBy(driver) && vehicle.isActive(), "VEHICLE_NOT_OWNED",
                "Vehicle does not belong to the driver");
    }

    private void validateRoute() {
        require(origin != null && destination != null && notBlank(originAddress) && notBlank(destinationAddress),
                "TRIP_INCOMPLETE", "Origin and destination are required");
        require(origin.distanceMetersTo(destination) >= MIN_ROUTE_METERS, "ROUTE_TOO_SHORT",
                "Origin and destination must be at least " + (int) MIN_ROUTE_METERS + " m apart");
    }

    private void validateSchedule() {
        require(departureTime != null && createdAt != null, "TRIP_INCOMPLETE", "Departure time is required");
        require(!departureTime.isBefore(createdAt.plus(MIN_LEAD_TIME)), "DEPARTURE_TOO_SOON",
                "Departure must be at least " + MIN_LEAD_TIME.toMinutes() + " minutes from now");
        require(!departureTime.isAfter(createdAt.plus(MAX_LEAD_TIME)), "DEPARTURE_TOO_FAR",
                "Departure must be within " + MAX_LEAD_TIME.toDays() + " days");
    }

    private void validateSeatsAndPrice() {
        require(seats >= 1 && seats <= Math.min(MAX_SEATS, vehicle.getSeats()), "INVALID_SEATS",
                "Seats must be between 1 and " + Math.min(MAX_SEATS, vehicle.getSeats()));
        require(pricePerSeat >= 0 && pricePerSeat <= MAX_PRICE, "INVALID_PRICE",
                "Price must be between 0 and " + MAX_PRICE);
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static void require(boolean condition, String code, String message) {
        if (!condition) {
            throw new BadRequestException(code, message);
        }
    }
}
