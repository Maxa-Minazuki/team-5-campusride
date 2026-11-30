package kz.campusride.trip.matching;

import java.util.List;
import kz.campusride.trip.Trip;

/**
 * Strategy pattern: different passengers need different ordering of the same search
 * results. Each algorithm is a separate class selected at runtime by its key, so a new
 * ordering is added as a new class without touching the search service.
 */
public interface RideMatchingStrategy {

    /**
     * Stable key used in the API, e.g. {@code ?strategy=nearest}.
     *
     * @return strategy key
     */
    String key();

    /**
     * Whether the strategy needs the pickup point of the passenger.
     *
     * @return true if origin coordinates are mandatory
     */
    default boolean requiresOrigin() {
        return false;
    }

    /**
     * Orders candidate trips from best to worst match.
     *
     * @param candidates open trips that passed the filters
     * @param context    who searches and from where
     * @return new sorted list
     */
    List<Trip> rank(List<Trip> candidates, MatchingContext context);
}
