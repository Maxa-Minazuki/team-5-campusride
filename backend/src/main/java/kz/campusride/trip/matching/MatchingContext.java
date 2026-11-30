package kz.campusride.trip.matching;

import kz.campusride.geo.GeoPoint;
import kz.campusride.user.User;

/**
 * Who is searching and from where.
 *
 * @param viewer the searching user
 * @param origin where the user wants to be picked up, may be null
 */
public record MatchingContext(User viewer, GeoPoint origin) {

    public boolean hasOrigin() {
        return origin != null;
    }
}
