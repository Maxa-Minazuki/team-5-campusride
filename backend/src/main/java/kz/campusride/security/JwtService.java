package kz.campusride.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.user.User;
import org.springframework.stereotype.Service;

/**
 * Issues and verifies signed JWT access tokens. The subject is the user id; role and
 * enabled flag are re-read from the database on every request, so a token never
 * grants more than the current account state allows.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final CampusRideProperties.Jwt settings;
    private final Clock clock;

    public JwtService(CampusRideProperties properties, Clock clock) {
        this.settings = properties.jwt();
        this.key = Keys.hmacShaKeyFor(settings.secret().getBytes(StandardCharsets.UTF_8));
        this.clock = clock;
    }

    public String issue(User user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(settings.expiration())))
                .signWith(key)
                .compact();
    }

    public long expiresInSeconds() {
        return settings.expiration().toSeconds();
    }

    /**
     * Extracts the user id from a valid, non-expired token.
     *
     * @param token raw token
     * @return user id, or empty when the token is invalid
     */
    public Optional<Long> parseUserId(String token) {
        try {
            String subject = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Optional.of(Long.parseLong(subject));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
