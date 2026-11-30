package kz.campusride.it;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for integration tests: the whole application against a real PostgreSQL +
 * PostGIS started by Testcontainers. The container is shared by all test classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "campusride.seed.enabled=false",
    "campusride.geocoding.base-url=http://localhost:1"
})
abstract class AbstractIntegrationTest {

    protected static final String PASSWORD = "Campus2026";
    protected static final double ORBITA_LAT = 43.2026;
    protected static final double ORBITA_LNG = 76.8913;
    protected static final double CAMPUS_LAT = 43.2556;
    protected static final double CAMPUS_LNG = 76.9441;

    @ServiceConnection
    static final PostgreSQLContainer<?> DATABASE = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"));

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    static {
        DATABASE.start();
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;
    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE notifications, ratings, chat_messages, bookings, trips, vehicles, users "
                + "RESTART IDENTITY CASCADE");
    }

    // ---- HTTP helpers ----

    protected ResultActions call(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    protected JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    // ---- domain helpers ----

    protected String register(String role) throws Exception {
        String email = role.toLowerCase() + SEQUENCE.incrementAndGet() + "@campus.edu.kz";
        Map<String, Object> form = Map.of("email", email, "password", PASSWORD, "fullName", "User " + email,
                "role", role, "facultyId", 1);
        return body(call(post("/api/v1/auth/register"), null, form).andExpect(status().isCreated()))
                .get("token").asText();
    }

    protected long userId(String token) throws Exception {
        return body(call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/users/me"),
                token, null)).get("id").asLong();
    }

    protected long createVehicle(String driverToken) throws Exception {
        Map<String, Object> form = Map.of("make", "Toyota", "model", "Camry", "color", "White",
                "plateNumber", "A" + SEQUENCE.incrementAndGet() + " KZ 02", "seats", 4);
        return body(call(post("/api/v1/vehicles"), driverToken, form).andExpect(status().isCreated()))
                .get("id").asLong();
    }

    protected long createTrip(String driverToken, int seats, Duration departsIn) throws Exception {
        return createTrip(driverToken, seats, departsIn, ORBITA_LAT, ORBITA_LNG);
    }

    protected long createTrip(String driverToken, int seats, Duration departsIn, double lat, double lng)
            throws Exception {
        long vehicleId = createVehicle(driverToken);
        Map<String, Object> form = Map.ofEntries(
                Map.entry("vehicleId", vehicleId),
                Map.entry("originAddress", "Orbita-1"), Map.entry("originLat", lat), Map.entry("originLng", lng),
                Map.entry("destinationAddress", "Campus"), Map.entry("destinationLat", CAMPUS_LAT),
                Map.entry("destinationLng", CAMPUS_LNG),
                Map.entry("departureTime", Instant.now().plus(departsIn).toString()),
                Map.entry("seats", seats), Map.entry("pricePerSeat", 400));
        return body(call(post("/api/v1/trips"), driverToken, form).andExpect(status().isCreated()))
                .get("id").asLong();
    }

    protected long book(String passengerToken, long tripId) throws Exception {
        return body(call(post("/api/v1/trips/" + tripId + "/bookings"), passengerToken, Map.of("seats", 1))
                .andExpect(status().isCreated())).get("id").asLong();
    }
}
