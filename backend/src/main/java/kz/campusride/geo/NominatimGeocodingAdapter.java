package kz.campusride.geo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import kz.campusride.config.CampusRideProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adapter pattern: converts the OpenStreetMap Nominatim API (string coordinates,
 * {@code display_name}, its own error behaviour) into the application's
 * {@link GeocodingPort}. Replacing the provider (2GIS, Google) means writing another
 * adapter; services and controllers stay unchanged.
 *
 * <p>Failures never break the user flow: on any provider error the adapter logs a
 * warning and returns an empty result, and the user can still pick a point on the map.
 */
@Component
public class NominatimGeocodingAdapter implements GeocodingPort {

    private static final Logger log = LoggerFactory.getLogger(NominatimGeocodingAdapter.class);
    private static final int RESULT_LIMIT = 5;
    private static final int CACHE_SIZE = 500;
    private static final String COUNTRY = "kz";

    private final RestClient client;
    private final Map<String, List<GeoPlace>> searchCache = Collections.synchronizedMap(new LruCache<>(CACHE_SIZE));

    public NominatimGeocodingAdapter(RestClient.Builder builder, CampusRideProperties properties) {
        CampusRideProperties.Geocoding settings = properties.geocoding();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(settings.timeout());
        factory.setReadTimeout(settings.timeout());
        this.client = builder
                .baseUrl(settings.baseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, settings.userAgent())
                .build();
    }

    @Override
    public List<GeoPlace> search(String query, String language) {
        String key = language + ":" + query.strip().toLowerCase(Locale.ROOT);
        List<GeoPlace> cached = searchCache.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            NominatimPlace[] places = client.get()
                    .uri(uri -> uri.path("/search")
                            .queryParam("format", "jsonv2")
                            .queryParam("q", query.strip())
                            .queryParam("countrycodes", COUNTRY)
                            .queryParam("limit", RESULT_LIMIT)
                            .queryParam("accept-language", language)
                            .build())
                    .retrieve()
                    .body(NominatimPlace[].class);
            List<GeoPlace> result = places == null ? List.of()
                    : Arrays.stream(places).map(NominatimPlace::toGeoPlace).flatMap(Optional::stream).toList();
            searchCache.put(key, result);
            return result;
        } catch (RestClientException ex) {
            log.warn("Geocoding search failed: {}", ex.getMessage());
            return List.of();
        }
    }

    @Override
    public Optional<GeoPlace> reverse(GeoPoint point, String language) {
        try {
            NominatimPlace place = client.get()
                    .uri(uri -> uri.path("/reverse")
                            .queryParam("format", "jsonv2")
                            .queryParam("lat", point.lat())
                            .queryParam("lon", point.lng())
                            .queryParam("accept-language", language)
                            .build())
                    .retrieve()
                    .body(NominatimPlace.class);
            return place == null ? Optional.empty() : place.toGeoPlace();
        } catch (RestClientException ex) {
            log.warn("Reverse geocoding failed: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Raw Nominatim response item; coordinates arrive as strings.
     *
     * @param lat         latitude as text
     * @param lon         longitude as text
     * @param displayName full address
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record NominatimPlace(String lat, String lon, @JsonProperty("display_name") String displayName) {

        Optional<GeoPlace> toGeoPlace() {
            if (lat == null || lon == null || displayName == null) {
                return Optional.empty();
            }
            try {
                return Optional.of(new GeoPlace(displayName, Double.parseDouble(lat), Double.parseDouble(lon)));
            } catch (NumberFormatException ex) {
                return Optional.empty();
            }
        }
    }

    /** Small LRU cache that keeps repeated lookups off the free public API. */
    private static final class LruCache<K, V> extends LinkedHashMap<K, V> {

        private final int capacity;

        LruCache(int capacity) {
            super(capacity, 0.75f, true);
            this.capacity = capacity;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            return size() > capacity;
        }
    }
}
