package kz.campusride.geo;

/**
 * WGS-84 coordinate.
 *
 * @param lat latitude in degrees
 * @param lng longitude in degrees
 */
public record GeoPoint(double lat, double lng) {

    private static final double EARTH_RADIUS_METERS = 6_371_000;
    private static final double MAX_LAT = 90;
    private static final double MAX_LNG = 180;

    public GeoPoint {
        if (Math.abs(lat) > MAX_LAT || Math.abs(lng) > MAX_LNG) {
            throw new IllegalArgumentException("Coordinates out of range: " + lat + ", " + lng);
        }
    }

    /**
     * Great-circle distance using the haversine formula. Accurate enough for city scale.
     *
     * @param other second point
     * @return distance in meters
     */
    public double distanceMetersTo(GeoPoint other) {
        double dLat = Math.toRadians(other.lat - lat);
        double dLng = Math.toRadians(other.lng - lng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(other.lat))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_METERS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
