package kz.campusride.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP client of the external geocoding API with timeouts and the User-Agent required
 * by the OpenStreetMap usage policy.
 */
@Configuration
public class GeocodingConfig {

    @Bean
    public RestClient geocodingRestClient(RestClient.Builder builder, CampusRideProperties properties) {
        CampusRideProperties.Geocoding settings = properties.geocoding();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(settings.timeout());
        factory.setReadTimeout(settings.timeout());
        return builder
                .baseUrl(settings.baseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, settings.userAgent())
                .build();
    }
}
