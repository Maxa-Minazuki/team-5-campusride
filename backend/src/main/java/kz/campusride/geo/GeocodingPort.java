package kz.campusride.geo;

import java.util.List;
import java.util.Optional;

/**
 * Address lookup used by the application. The application depends on this interface,
 * never on a concrete provider API.
 */
public interface GeocodingPort {

    /**
     * Finds places matching a free-text query.
     *
     * @param query    address or place name
     * @param language preferred language code (kk, ru)
     * @return up to five places, empty if the provider is unavailable
     */
    List<GeoPlace> search(String query, String language);

    /**
     * Finds the address of a point picked on the map.
     *
     * @param point    coordinates
     * @param language preferred language code
     * @return address, empty if unknown or the provider is unavailable
     */
    Optional<GeoPlace> reverse(GeoPoint point, String language);

    /**
     * Found place.
     *
     * @param label human-readable address
     * @param lat   latitude
     * @param lng   longitude
     */
    record GeoPlace(String label, double lat, double lng) {
    }
}
