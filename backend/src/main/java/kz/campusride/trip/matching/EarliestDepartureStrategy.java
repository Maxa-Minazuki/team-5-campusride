package kz.campusride.trip.matching;

import java.util.Comparator;
import java.util.List;
import kz.campusride.trip.Trip;
import org.springframework.stereotype.Component;

/**
 * Soonest departure first. Default ordering.
 */
@Component
public class EarliestDepartureStrategy implements RideMatchingStrategy {

    public static final String KEY = "earliest";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public List<Trip> rank(List<Trip> candidates, MatchingContext context) {
        return candidates.stream()
                .sorted(Comparator.comparing(Trip::getDepartureTime).thenComparing(Trip::getId))
                .toList();
    }
}
