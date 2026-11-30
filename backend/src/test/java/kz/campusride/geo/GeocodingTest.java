package kz.campusride.geo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import kz.campusride.geo.GeocodingPort.GeoPlace;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("Adapter pattern: Nominatim -> GeocodingPort")
class GeocodingTest {

    private MockRestServiceServer server;
    private NominatimGeocodingAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://geo.test")
                .defaultHeader("User-Agent", "CampusRide-Test");
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new NominatimGeocodingAdapter(builder.build());
    }

    @Test
    void shouldConvertProviderFormatIntoGeoPlaces() {
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.startsWith("https://geo.test/search")))
                .andExpect(header("User-Agent", "CampusRide-Test"))
                .andRespond(withSuccess("""
                        [{"lat":"43.2380","lon":"76.9450","display_name":"Abay avenue, Almaty"},
                         {"lat":"oops","lon":"76.1","display_name":"broken"}]
                        """, MediaType.APPLICATION_JSON));

        List<GeoPlace> places = adapter.search("Abay", "ru");

        assertThat(places).containsExactly(new GeoPlace("Abay avenue, Almaty", 43.2380, 76.9450));
    }

    @Test
    void shouldServeRepeatedQueryFromCache() {
        server.expect(ExpectedCount.once(), requestTo(org.hamcrest.Matchers.startsWith("https://geo.test/search")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        adapter.search("Dostyk", "ru");
        adapter.search("  dostyk ", "ru");

        server.verify();
    }

    @Test
    void shouldReturnEmptyResult_whenProviderFails() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://geo.test/reverse")))
                .andRespond(withServerError());

        assertThat(adapter.reverse(new GeoPoint(43.2, 76.9), "kk")).isEmpty();
    }

    @Test
    void shouldComputeDistanceBetweenAlmatyPoints() {
        GeoPoint orbita = new GeoPoint(43.2026, 76.8913);
        GeoPoint campus = new GeoPoint(43.2556, 76.9441);

        assertThat(orbita.distanceMetersTo(campus)).isBetween(7000.0, 7500.0);
        assertThat(orbita.distanceMetersTo(orbita)).isZero();
    }

    @Test
    void shouldRejectInvalidCoordinates() {
        assertThatThrownBy(() -> new GeoPoint(91, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GeoPoint(0, -181)).isInstanceOf(IllegalArgumentException.class);
    }
}
