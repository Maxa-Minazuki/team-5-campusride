package kz.campusride.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SafetyIT extends AbstractIntegrationTest {

    @Test
    void shouldDeliverComplaintToAdmin_whoResolvesIt() throws Exception {
        String admin = register("PASSENGER");
        jdbc.update("update users set role = 'ADMIN' where id = ?", userId(admin));
        String driver = register("DRIVER");
        String passenger = register("PASSENGER");
        long tripId = createTrip(driver, 2, Duration.ofHours(2));
        long bookingId = book(passenger, tripId);
        call(post("/api/v1/bookings/" + bookingId + "/confirm"), driver, null);

        call(post("/api/v1/trips/" + tripId + "/complaints"), passenger,
                Map.of("reportedId", userId(driver), "reason", "UNSAFE_DRIVING", "comment", "Тым жылдам жүрді"))
                .andExpect(status().isCreated());

        call(get("/api/v1/notifications"), admin, null)
                .andExpect(jsonPath("$.content[0].type").value("COMPLAINT_FILED"));
        JsonNode open = body(call(get("/api/v1/admin/complaints"), admin, null).andExpect(status().isOk()));
        assertThat(open.get("totalElements").asInt()).isEqualTo(1);
        long complaintId = open.get("content").get(0).get("id").asLong();
        call(post("/api/v1/admin/complaints/" + complaintId + "/resolve"), admin, null)
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        call(get("/api/v1/admin/complaints"), passenger, null).andExpect(status().isForbidden());
    }

    @Test
    void shouldShowSharedTripToAnyoneWithTheLink_withoutContactData() throws Exception {
        String driver = register("DRIVER");
        String passenger = register("PASSENGER");
        String stranger = register("PASSENGER");
        long tripId = createTrip(driver, 2, Duration.ofHours(2));
        call(post("/api/v1/bookings/" + book(passenger, tripId) + "/confirm"), driver, null);

        call(post("/api/v1/trips/" + tripId + "/share"), stranger, null).andExpect(status().isForbidden());
        JsonNode link = body(call(post("/api/v1/trips/" + tripId + "/share"), passenger, null)
                .andExpect(status().isOk()));
        String token = link.get("token").asText();
        assertThat(link.get("url").asText()).endsWith("/s/" + token);

        String publicJson = call(get("/api/v1/public/trips/" + token), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plateNumber").exists())
                .andExpect(jsonPath("$.seatsTaken").value(1))
                .andReturn().getResponse().getContentAsString();
        assertThat(publicJson).doesNotContain("\"email\"").doesNotContain("\"phone\"").doesNotContain("\"id\"");
        call(get("/api/v1/public/trips/not-a-real-token"), null, null).andExpect(status().isNotFound());
    }

    @Test
    void shouldBlockLoginAfterFiveFailures() throws Exception {
        String token = register("PASSENGER");
        String email = body(call(get("/api/v1/users/me"), token, null)).get("email").asText();
        Map<String, String> wrong = Map.of("email", email, "password", "wrong-password1");
        for (int i = 0; i < 5; i++) {
            call(post("/api/v1/auth/login"), null, wrong).andExpect(status().isUnauthorized());
        }

        call(post("/api/v1/auth/login"), null, Map.of("email", email, "password", PASSWORD))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));
    }
}
