package kz.campusride.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import kz.campusride.trip.StaleTripExpirer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class BookingIT extends AbstractIntegrationTest {

    private static final int COMPETITORS = 6;

    @Autowired
    private StaleTripExpirer expirer;

    @Test
    void shouldGiveLastSeatToExactlyOnePassenger_underConcurrentRequests() throws Exception {
        String driver = register("DRIVER");
        long tripId = createTrip(driver, 1, Duration.ofHours(2));
        List<String> passengers = new ArrayList<>();
        for (int i = 0; i < COMPETITORS; i++) {
            passengers.add(register("PASSENGER"));
        }

        List<Integer> statuses = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(COMPETITORS);
        try {
            List<Callable<Integer>> attempts = passengers.stream().<Callable<Integer>>map(token -> () ->
                    call(post("/api/v1/trips/" + tripId + "/bookings"), token, Map.of("seats", 1))
                            .andReturn().getResponse().getStatus()).toList();
            for (Future<Integer> f : pool.invokeAll(attempts)) {
                statuses.add(f.get());
            }
        } finally {
            pool.shutdown();
        }

        assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(COMPETITORS - 1);
        assertThat(jdbc.queryForObject("select available_seats from trips where id = ?", Integer.class, tripId))
                .isZero();
        assertThat(jdbc.queryForObject("select count(*) from bookings where trip_id = ?", Integer.class, tripId))
                .isEqualTo(1);
    }

    @Test
    void shouldReopenFullTrip_whenPassengerCancels() throws Exception {
        String driver = register("DRIVER");
        String passenger = register("PASSENGER");
        String seeker = register("PASSENGER");
        long tripId = createTrip(driver, 1, Duration.ofHours(2));
        long bookingId = book(passenger, tripId);
        assertThat(searchIds(seeker)).doesNotContain(tripId);

        call(post("/api/v1/bookings/" + bookingId + "/cancel"), passenger, null)
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(searchIds(seeker)).contains(tripId);
        call(get("/api/v1/trips/" + tripId), seeker, null)
                .andExpect(jsonPath("$.trip.status").value("OPEN"))
                .andExpect(jsonPath("$.trip.availableSeats").value(1))
                .andExpect(jsonPath("$.viewer.canBook").value(true));
    }

    @Test
    void shouldNotifyDriverAndPassenger_throughDomainEvents() throws Exception {
        String driver = register("DRIVER");
        String passenger = register("PASSENGER");
        long tripId = createTrip(driver, 2, Duration.ofHours(2));
        long bookingId = book(passenger, tripId);
        call(post("/api/v1/bookings/" + bookingId + "/confirm"), driver, null);

        call(get("/api/v1/notifications"), driver, null)
                .andExpect(jsonPath("$.content[0].type").value("BOOKING_REQUESTED"))
                .andExpect(jsonPath("$.content[0].tripId").value(tripId));
        call(get("/api/v1/notifications/unread-count"), passenger, null).andExpect(jsonPath("$.count").value(1));
        call(post("/api/v1/notifications/read-all"), passenger, null);
        call(get("/api/v1/notifications/unread-count"), passenger, null).andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void shouldAutoRejectPendingRequests_whenDriverStartsTrip() throws Exception {
        String driver = register("DRIVER");
        String latecomer = register("PASSENGER");
        long tripId = createTrip(driver, 2, Duration.ofMinutes(30));
        long pendingId = book(latecomer, tripId);

        call(post("/api/v1/trips/" + tripId + "/start"), driver, null);

        JsonNode mine = body(call(get("/api/v1/bookings/my"), latecomer, null));
        assertThat(mine.get("content").get(0).get("id").asLong()).isEqualTo(pendingId);
        assertThat(mine.get("content").get(0).get("status").asText()).isEqualTo("REJECTED");
        call(post("/api/v1/trips/" + tripId + "/bookings"), latecomer, Map.of("seats", 1))
                .andExpect(jsonPath("$.code").value("TRIP_NOT_BOOKABLE"));
    }

    @Test
    void shouldExpireTripNeverStarted_andReleasePassengers() throws Exception {
        String driver = register("DRIVER");
        String passenger = register("PASSENGER");
        long tripId = createTrip(driver, 2, Duration.ofHours(2));
        book(passenger, tripId);
        jdbc.update("update trips set departure_time = now() - interval '3 hours' where id = ?", tripId);

        int expired = expirer.expireStaleTrips();

        assertThat(expired).isEqualTo(1);
        call(get("/api/v1/trips/" + tripId), passenger, null)
                .andExpect(jsonPath("$.trip.status").value("CANCELLED"));
        call(get("/api/v1/bookings/my"), passenger, null)
                .andExpect(jsonPath("$.content[0].status").value("CANCELLED"));
        call(get("/api/v1/notifications"), passenger, null)
                .andExpect(jsonPath("$.content[0].type").value("TRIP_CANCELLED"));
    }

    private List<Long> searchIds(String token) throws Exception {
        JsonNode page = body(call(get("/api/v1/trips"), token, null));
        List<Long> ids = new ArrayList<>();
        page.get("content").forEach(trip -> ids.add(trip.get("id").asLong()));
        return ids;
    }
}
