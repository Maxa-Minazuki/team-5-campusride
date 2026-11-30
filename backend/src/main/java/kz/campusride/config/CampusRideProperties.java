package kz.campusride.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed application settings from the {@code campusride.*} section of application.yml.
 *
 * @param jwt                 token settings
 * @param allowedEmailDomains university e-mail domains accepted at registration
 * @param corsOrigins         frontend origins allowed by CORS
 * @param seed                demo data settings
 * @param geocoding           external geocoding API settings
 */
@ConfigurationProperties(prefix = "campusride")
public record CampusRideProperties(
        Jwt jwt,
        List<String> allowedEmailDomains,
        List<String> corsOrigins,
        Seed seed,
        Geocoding geocoding) {

    /**
     * JWT settings.
     *
     * @param secret     HMAC secret, at least 32 bytes
     * @param expiration token lifetime
     */
    public record Jwt(String secret, Duration expiration) {

        private static final int MIN_SECRET_BYTES = 32;

        public Jwt {
            if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
                throw new IllegalArgumentException("campusride.jwt.secret must be at least 32 bytes long");
            }
        }
    }

    /**
     * Demo data settings.
     *
     * @param enabled whether demo users and trips are created on an empty database
     */
    public record Seed(boolean enabled) {
    }

    /**
     * Geocoding provider settings.
     *
     * @param baseUrl   provider base URL
     * @param userAgent User-Agent header required by the provider usage policy
     * @param timeout   connect and read timeout
     */
    public record Geocoding(String baseUrl, String userAgent, Duration timeout) {
    }
}
