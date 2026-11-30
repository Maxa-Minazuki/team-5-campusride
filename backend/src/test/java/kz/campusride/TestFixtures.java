package kz.campusride;

import java.time.Duration;
import java.time.Instant;
import kz.campusride.booking.Booking;
import kz.campusride.geo.GeoPoint;
import kz.campusride.trip.Trip;
import kz.campusride.user.Faculty;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.vehicle.Vehicle;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Builders of domain objects for unit tests. Ids are normally assigned by the database,
 * so tests set them through reflection.
 */
public final class TestFixtures {

    public static final Instant NOW = Instant.parse("2026-12-01T03:00:00Z");
    public static final GeoPoint ORBITA = new GeoPoint(43.2026, 76.8913);
    public static final GeoPoint CAMPUS = new GeoPoint(43.2556, 76.9441);

    private TestFixtures() {
    }

    public static User user(long id, Role role) {
        return user(id, role, null);
    }

    public static User user(long id, Role role, Faculty faculty) {
        User user = new User("user" + id + "@campus.edu.kz", "hash", "User " + id, role, faculty);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static Faculty faculty(long id, String code) {
        Faculty faculty = new Faculty(code, code + " kk", code + " ru");
        ReflectionTestUtils.setField(faculty, "id", id);
        return faculty;
    }

    public static Vehicle vehicle(long id, User owner, int seats) {
        Vehicle vehicle = new Vehicle(owner, "Toyota", "Camry", "White", "123 ABC 02", seats);
        ReflectionTestUtils.setField(vehicle, "id", id);
        return vehicle;
    }

    /**
     * Open trip departing in two hours.
     *
     * @param id     trip id
     * @param driver driver with role DRIVER
     * @param seats  offered seats
     * @return trip
     */
    public static Trip trip(long id, User driver, int seats) {
        return trip(id, driver, seats, ORBITA, NOW.plus(Duration.ofHours(2)));
    }

    public static Trip trip(long id, User driver, int seats, GeoPoint origin, Instant departure) {
        Trip trip = Trip.builder()
                .driver(driver)
                .vehicle(vehicle(id, driver, Math.max(seats, 4)))
                .from("Origin " + id, origin)
                .to("Campus", CAMPUS)
                .departureTime(departure)
                .seats(seats)
                .pricePerSeat(300)
                .createdAt(NOW)
                .build();
        ReflectionTestUtils.setField(trip, "id", id);
        return trip;
    }

    public static Booking booking(long id, Trip trip, User passenger, int seats) {
        trip.reserveSeats(seats);
        Booking booking = new Booking(trip, passenger, seats, NOW);
        ReflectionTestUtils.setField(booking, "id", id);
        return booking;
    }
}
