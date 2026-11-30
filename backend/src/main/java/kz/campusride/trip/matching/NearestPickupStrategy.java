package kz.campusride.trip.matching;

import java.util.Comparator;
import java.util.List;
import kz.campusride.trip.Trip;
import org.springframework.stereotype.Component;

/**
 * Trips whose starting point is closest to the passenger first; ties by departure time.
 */
@Component
public class NearestPickupStrategy implements RideMatchingStrategy {

    public static final String KEY = "nearest";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public boolean requiresOrigin() {
        return true;
    }

    @Override
    public List<Trip> rank(List<Trip> candidates, MatchingContext context) {
        Comparator<Trip> byDistance = Comparator.comparingDouble(
                trip -> trip.origin().distanceMetersTo(context.origin()));
        return candidates.stream()
                .sorted(byDistance.thenComparing(Trip::getDepartureTime).thenComparing(Trip::getId))
                .toList();
    }
}
