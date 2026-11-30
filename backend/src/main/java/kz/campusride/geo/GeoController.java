package kz.campusride.geo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import kz.campusride.geo.GeocodingPort.GeoPlace;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Address search for the map pickers.
 */
@RestController
@RequestMapping("/api/v1/geo")
@Tag(name = "Geocoding", description = "Address search through OpenStreetMap (external API)")
public class GeoController {

    private static final String LANG_REGEX = "^(kk|ru|en)$";

    private final GeocodingPort geocoding;

    public GeoController(GeocodingPort geocoding) {
        this.geocoding = geocoding;
    }

    @GetMapping("/search")
    @Operation(summary = "Find addresses in Kazakhstan")
    public List<GeoPlace> search(@RequestParam @Size(min = 3, max = 200) String q,
                                 @RequestParam(defaultValue = "ru") @Pattern(regexp = LANG_REGEX) String lang) {
        return geocoding.search(q, lang);
    }

    @GetMapping("/reverse")
    @Operation(summary = "Address of a point picked on the map (204 if unknown)")
    public ResponseEntity<GeoPlace> reverse(@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
                                            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lng,
                                            @RequestParam(defaultValue = "ru") @Pattern(regexp = LANG_REGEX)
                                            String lang) {
        return geocoding.reverse(new GeoPoint(lat, lng), lang)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
