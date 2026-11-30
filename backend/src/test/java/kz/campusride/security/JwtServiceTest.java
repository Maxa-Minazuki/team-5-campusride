package kz.campusride.security;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.user.Role;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-bytes-long";

    private static JwtService serviceAt(java.time.Instant now, String secret) {
        CampusRideProperties properties = new CampusRideProperties(
                new CampusRideProperties.Jwt(secret, Duration.ofHours(1)), List.of("edu.kz"), List.of(),
                new CampusRideProperties.Seed(false), null);
        return new JwtService(properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void shouldReturnUserId_forTokenItIssued() {
        JwtService service = serviceAt(NOW, SECRET);

        String token = service.issue(user(42, Role.DRIVER));

        assertThat(service.parseUserId(token)).contains(42L);
    }

    @Test
    void shouldRejectExpiredToken() {
        String token = serviceAt(NOW, SECRET).issue(user(42, Role.DRIVER));

        assertThat(serviceAt(NOW.plus(Duration.ofHours(2)), SECRET).parseUserId(token)).isEmpty();
    }

    @Test
    void shouldRejectTokenSignedWithAnotherKey_andGarbage() {
        String foreign = serviceAt(NOW, "another-secret-that-is-also-32-bytes-long").issue(user(1, Role.ADMIN));
        JwtService service = serviceAt(NOW, SECRET);

        assertThat(service.parseUserId(foreign)).isEmpty();
        assertThat(service.parseUserId("not-a-jwt")).isEmpty();
    }

    @Test
    void shouldRefuseShortSecret() {
        assertThatThrownBy(() -> new CampusRideProperties.Jwt("short", Duration.ofHours(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
