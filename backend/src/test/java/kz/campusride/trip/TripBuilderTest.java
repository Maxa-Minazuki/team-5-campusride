package kz.campusride.trip;

import static kz.campusride.TestFixtures.CAMPUS;
import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.ORBITA;
import static kz.campusride.TestFixtures.user;
import static kz.campusride.TestFixtures.vehicle;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import kz.campusride.common.ApiException;
import kz.campusride.common.BadRequestException;
import kz.campusride.geo.GeoPoint;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.vehicle.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Builder pattern: trip creation rules")
class TripBuilderTest {

    private User driver;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        driver = user(1, Role.DRIVER);
        vehicle = vehicle(1, driver, 4);
    }

    private TripBuilder validBuilder() {
        return Trip.builder()
                .driver(driver)
                .vehicle(vehicle)
                .from("Orbita", ORBITA)
                .to("Campus", CAMPUS)
                .departureTime(NOW.plus(Duration.ofHours(1)))
                .seats(3)
                .pricePerSeat(400)
                .createdAt(NOW);
    }

    private static String codeOf(Runnable action) {
        try {
            action.run();
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    @Test
    void shouldBuildOpenTrip_whenAllFieldsValid() {
        Trip trip = validBuilder().notes("  AC on  ").build();

        assertThat(trip.getStatus()).isEqualTo(TripStatus.OPEN);
        assertThat(trip.getAvailableSeats()).isEqualTo(3);
        assertThat(trip.getTotalSeats()).isEqualTo(3);
        assertThat(trip.getNotes()).isEqualTo("AC on");
    }

    @Test
    void shouldStoreNullNotes_whenNotesBlank() {
        assertThat(validBuilder().notes("   ").build().getNotes()).isNull();
    }

    @Test
    void shouldReject_whenUserIsNotDriver() {
        User passenger = user(2, Role.PASSENGER);

        assertThat(codeOf(() -> validBuilder().driver(passenger).vehicle(vehicle(2, passenger, 4)).build()))
                .isEqualTo("NOT_A_DRIVER");
    }

    @Test
    void shouldReject_whenVehicleBelongsToAnotherDriver() {
        Vehicle foreign = vehicle(2, user(3, Role.DRIVER), 4);

        assertThat(codeOf(() -> validBuilder().vehicle(foreign).build())).isEqualTo("VEHICLE_NOT_OWNED");
    }

    @Test
    void shouldReject_whenSeatsExceedVehicleCapacity() {
        assertThat(codeOf(() -> validBuilder().seats(5).build())).isEqualTo("INVALID_SEATS");
        assertThat(codeOf(() -> validBuilder().seats(0).build())).isEqualTo("INVALID_SEATS");
    }

    @Test
    void shouldReject_whenOriginEqualsDestination() {
        GeoPoint almostSame = new GeoPoint(ORBITA.lat() + 0.0001, ORBITA.lng());

        assertThat(codeOf(() -> validBuilder().to("Same", almostSame).build())).isEqualTo("ROUTE_TOO_SHORT");
    }

    @Test
    void shouldReject_whenDepartureTooSoonOrTooFar() {
        assertThat(codeOf(() -> validBuilder().departureTime(NOW.plus(Duration.ofMinutes(5))).build()))
                .isEqualTo("DEPARTURE_TOO_SOON");
        assertThat(codeOf(() -> validBuilder().departureTime(NOW.plus(Duration.ofDays(31))).build()))
                .isEqualTo("DEPARTURE_TOO_FAR");
    }

    @Test
    void shouldReject_whenPriceNegative() {
        assertThat(codeOf(() -> validBuilder().pricePerSeat(-1).build())).isEqualTo("INVALID_PRICE");
    }

    @Test
    void shouldReject_whenRequiredFieldMissing() {
        assertThatThrownBy(() -> Trip.builder().createdAt(NOW).build())
                .isInstanceOf(BadRequestException.class);
        assertThat(codeOf(() -> validBuilder().from(" ", ORBITA).build())).isEqualTo("TRIP_INCOMPLETE");
    }
}
