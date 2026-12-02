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
 * @param security            brute-force protection and production mode
 * @param telegram            Telegram bot notifications
 * @param publicUrl           address of the web app, used in links sent outside the site
 */
@ConfigurationProperties(prefix = "campusride")
public record CampusRideProperties(
        Jwt jwt,
        List<String> allowedEmailDomains,
        List<String> corsOrigins,
        Seed seed,
        Geocoding geocoding,
        Security security,
        Telegram telegram,
        String publicUrl) {

    /** Marker contained in every development default secret shipped with the project. */
    static final String DEFAULT_SECRET_MARKER = "change-me";

    /**
     * Refuses to start a production instance with development settings: a public secret
     * would let anyone forge tokens, and demo accounts have a published password.
     */
    public CampusRideProperties {
        if (security != null && security.production()) {
            if (jwt.secret().contains(DEFAULT_SECRET_MARKER)) {
                throw new IllegalStateException(
                        "Production mode needs a real JWT_SECRET, not the development default");
            }
            if (seed != null && seed.enabled()) {
                throw new IllegalStateException(
                        "Production mode must not create demo accounts (set SEED_DEMO_DATA=false)");
            }
        }
    }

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

    /**
     * Security settings.
     *
     * @param loginMaxAttempts failed logins per e-mail allowed inside the window
     * @param loginWindow      sliding window for counting failed logins
     * @param production       strict mode: no default secret, no demo data
     */
    public record Security(int loginMaxAttempts, Duration loginWindow, boolean production) {
    }

    /**
     * Telegram bot settings. Notifications are sent only when a token is configured.
     *
     * @param botToken     token from @BotFather, empty to disable
     * @param botUsername  bot username without @, used in the deep link
     * @param apiUrl       Bot API base URL
     * @param pollInterval how often new messages to the bot are fetched
     */
    public record Telegram(String botToken, String botUsername, String apiUrl, Duration pollInterval) {

        public boolean enabled() {
            return botToken != null && !botToken.isBlank() && botUsername != null && !botUsername.isBlank();
        }
    }
}
