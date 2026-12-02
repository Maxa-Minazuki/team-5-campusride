package kz.campusride.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import kz.campusride.common.TooManyRequestsException;
import kz.campusride.config.CampusRideProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Brute-force protection for login. Failed attempts are counted per e-mail and per client
 * address in a sliding window; when either limit is reached, further attempts get 429
 * until the oldest failure leaves the window. A successful login clears the e-mail counter.
 *
 * <p>Counters live in memory, which is enough for a single backend instance.
 */
@Component
public class LoginAttemptLimiter {

    /** One address may try more accounts than one account may be tried (shared campus Wi-Fi). */
    static final int ADDRESS_FACTOR = 4;
    private static final long CLEANUP_INTERVAL_MS = 10 * 60 * 1000L;

    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;

    public LoginAttemptLimiter(CampusRideProperties properties, Clock clock) {
        this.maxAttempts = properties.security().loginMaxAttempts();
        this.window = properties.security().loginWindow();
        this.clock = clock;
    }

    /**
     * Throws 429 when the e-mail or the address has used up its attempts.
     *
     * @param email   login e-mail
     * @param address client address
     */
    public void check(String email, String address) {
        Instant now = clock.instant();
        long wait = Math.max(waitSeconds(emailKey(email), maxAttempts, now),
                waitSeconds(addressKey(address), maxAttempts * ADDRESS_FACTOR, now));
        if (wait > 0) {
            throw new TooManyRequestsException("TOO_MANY_ATTEMPTS",
                    "Too many failed login attempts, try again in " + wait + " seconds", wait);
        }
    }

    public void recordFailure(String email, String address) {
        Instant now = clock.instant();
        add(emailKey(email), now);
        add(addressKey(address), now);
    }

    public void recordSuccess(String email) {
        failures.remove(emailKey(email));
    }

    /** Drops counters whose failures all left the window, so memory does not grow forever. */
    @Scheduled(fixedDelay = CLEANUP_INTERVAL_MS)
    public void evictExpired() {
        Instant now = clock.instant();
        failures.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                prune(entry.getValue(), now);
                return entry.getValue().isEmpty();
            }
        });
    }

    private long waitSeconds(String key, int limit, Instant now) {
        Deque<Instant> attempts = failures.get(key);
        if (attempts == null) {
            return 0;
        }
        synchronized (attempts) {
            prune(attempts, now);
            if (attempts.size() < limit) {
                return 0;
            }
            return Math.max(1, Duration.between(now, attempts.peekFirst().plus(window)).toSeconds());
        }
    }

    private void add(String key, Instant now) {
        Deque<Instant> attempts = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (attempts) {
            prune(attempts, now);
            attempts.addLast(now);
        }
    }

    private void prune(Deque<Instant> attempts, Instant now) {
        while (!attempts.isEmpty() && !attempts.peekFirst().plus(window).isAfter(now)) {
            attempts.pollFirst();
        }
    }

    private static String emailKey(String email) {
        return "email:" + (email == null ? "" : email.strip().toLowerCase(Locale.ROOT));
    }

    private static String addressKey(String address) {
        return "addr:" + address;
    }
}
