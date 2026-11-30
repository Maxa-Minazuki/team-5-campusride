package kz.campusride.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TripFlowIT extends AbstractIntegrationTest {

    @Test
    void shouldRunWholeTripLifecycle_fromPublishingToRating() throws Exception {
        String driver = register("DRIVER");
        String passenger = register("PASSENGER");
        long driverId = userId(driver);
        long tripId = createTrip(driver, 3, Duration.ofMinutes(30));

        long bookingId = book(passenger, tripId);
        call(post("/api/v1/bookings/" + bookingId + "/confirm"), driver, null)
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        call(post("/api/v1/trips/" + tripId + "/messages"), passenger, Map.of("text", "Сәлем!"))
                .andExpect(status().isCreated());
        call(post("/api/v1/trips/" + tripId + "/start"), driver, null)
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        call(post("/api/v1/trips/" + tripId + "/complete"), driver, null)
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        call(post("/api/v1/trips/" + tripId + "/ratings"), passenger, Map.of("rateeId", driverId, "score", 4))
                .andExpect(status().isCreated());

        call(get("/api/v1/users/" + driverId), passenger, null)
                .andExpect(jsonPath("$.rating").value(4.0))
                .andExpect(jsonPath("$.ratingCount").value(1));
        JsonNode chat = body(call(get("/api/v1/trips/" + tripId + "/messages"), driver, null));
        assertThat(chat.get("content").toString())
                .contains("Сәлем!", "PASSENGER_JOINED", "TRIP_STARTED", "TRIP_COMPLETED");
    }

    @Test
    void shouldFindOnlyTripsInsideRadius_usingPostgis() throws Exception {
        String driver = register("DRIVER");
        long near = createTrip(driver, 3, Duration.ofHours(2), ORBITA_LAT, ORBITA_LNG);
        createTrip(driver, 3, Duration.ofHours(2), 43.3392, 76.9496);
        String passenger = register("PASSENGER");

        JsonNode result = body(call(get("/api/v1/trips?originLat=43.2030&originLng=76.8920&radiusKm=2"),
                passenger, null).andExpect(status().isOk()));

        assertThat(result.get("totalElements").asInt()).isEqualTo(1);
        assertThat(result.get("content").get(0).get("id").asLong()).isEqualTo(near);
        assertThat(result.get("content").get(0).get("distanceMeters").asLong()).isLessThan(200);
    }

    @Test
    void shouldEnforceRolesAndOwnership() throws Exception {
        String driver = register("DRIVER");
        String otherDriver = register("DRIVER");
        String passenger = register("PASSENGER");
        long tripId = createTrip(driver, 3, Duration.ofMinutes(30));

        call(post("/api/v1/vehicles"), passenger, Map.of("make", "A", "model", "B", "color", "C",
                "plateNumber", "111 AAA 02", "seats", 4)).andExpect(status().isForbidden());
        call(post("/api/v1/trips/" + tripId + "/start"), otherDriver, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_TRIP_DRIVER"));
        call(get("/api/v1/trips/" + tripId + "/messages"), passenger, null)
                .andExpect(status().isForbidden());
        call(get("/api/v1/trips/" + tripId + "/bookings"), otherDriver, null)
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnFieldViolations_forInvalidTrip() throws Exception {
        String driver = register("DRIVER");
        long vehicleId = createVehicle(driver);

        call(post("/api/v1/trips"), driver, Map.of("vehicleId", vehicleId, "seats", 0, "pricePerSeat", -5))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations[?(@.field == 'seats')]").exists())
                .andExpect(jsonPath("$.violations[?(@.field == 'originAddress')]").exists());
    }

    @Test
    void shouldReturnUnifiedNotFound() throws Exception {
        String passenger = register("PASSENGER");

        call(get("/api/v1/trips/999999"), passenger, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TRIP_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/v1/trips/999999"));
    }

    @Test
    void shouldExposeOpenApiDocumentation() throws Exception {
        call(get("/v3/api-docs"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/trips']").exists());
    }
}
