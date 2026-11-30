package kz.campusride.it;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;

class AuthIT extends AbstractIntegrationTest {

    @Test
    void shouldRegisterLoginAndReturnProfile_withHashedPassword() throws Exception {
        String token = register("PASSENGER");
        String email = body(call(get("/api/v1/users/me"), token, null)).get("email").asText();

        call(post("/api/v1/auth/login"), null, Map.of("email", email.toUpperCase(), "password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("PASSENGER"));
        String hash = jdbc.queryForObject("select password_hash from users where email = ?", String.class, email);
        org.assertj.core.api.Assertions.assertThat(hash).startsWith("$2").doesNotContain(PASSWORD);
    }

    @Test
    void shouldRejectRegistration_withNonUniversityEmailOrInvalidFields() throws Exception {
        call(post("/api/v1/auth/register"), null, Map.of("email", "me@gmail.com", "password", PASSWORD,
                "fullName", "Me", "role", "PASSENGER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMAIL_DOMAIN_NOT_ALLOWED"));
        call(post("/api/v1/auth/register"), null, Map.of("email", "bad", "password", "short",
                "fullName", "", "role", "PASSENGER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
    }

    @Test
    void shouldReturn401_withoutOrWithInvalidToken() throws Exception {
        call(get("/api/v1/trips"), null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        call(get("/api/v1/trips"), "forged.token.value", null).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldCutOffBlockedUserImmediately_evenWithValidToken() throws Exception {
        String admin = register("PASSENGER");
        jdbc.update("update users set role = 'ADMIN' where id = ?", userId(admin));
        String victim = register("PASSENGER");
        long victimId = userId(victim);

        call(get("/api/v1/admin/stats"), victim, null).andExpect(status().isForbidden());
        call(patch("/api/v1/admin/users/" + victimId + "/status"), admin, Map.of("enabled", false))
                .andExpect(status().isOk());

        call(get("/api/v1/users/me"), victim, null).andExpect(status().isUnauthorized());
    }
}
