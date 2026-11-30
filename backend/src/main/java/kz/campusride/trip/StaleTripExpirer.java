package kz.campusride.trip;

import java.time.Clock;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cancels trips that the driver never started: without this, a forgotten trip would stay
 * OPEN forever and its passengers' bookings would hang. Each trip is cancelled in its own
 * transaction through {@link TripService}, so passengers are notified as usual.
 */
@Component
public class StaleTripExpirer {

    /** How long after the planned departure an unstarted trip is still kept open. */
    static final Duration GRACE_PERIOD = Duration.ofHours(2);
    private static final long CHECK_INTERVAL_MS = 5 * 60 * 1000L;
    private static final Logger log = LoggerFactory.getLogger(StaleTripExpirer.class);

    private final TripRepository tripRepository;
    private final TripService tripService;
    private final Clock clock;

    public StaleTripExpirer(TripRepository tripRepository, TripService tripService, Clock clock) {
        this.tripRepository = tripRepository;
        this.tripService = tripService;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = CHECK_INTERVAL_MS, initialDelay = CHECK_INTERVAL_MS)
    public int expireStaleTrips() {
        List<Long> stale = tripRepository.findIdsByStatusInAndDepartureBefore(
                EnumSet.of(TripStatus.OPEN, TripStatus.FULL), clock.instant().minus(GRACE_PERIOD));
        int expired = 0;
        for (Long tripId : stale) {
            try {
                tripService.expire(tripId);
                expired++;
            } catch (RuntimeException ex) {
                // The driver may have started the trip a moment ago; the next run re-checks.
                log.warn("Could not expire trip {}: {}", tripId, ex.getMessage());
            }
        }
        if (expired > 0) {
            log.info("Expired {} trip(s) that were never started", expired);
        }
        return expired;
    }
}
