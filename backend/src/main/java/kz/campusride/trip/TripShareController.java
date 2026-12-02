package kz.campusride.trip;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.campusride.security.AuthUser;
import kz.campusride.trip.TripShareService.PublicTrip;
import kz.campusride.trip.TripShareService.ShareLink;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public share links of trips.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Share", description = "Show a trip to a friend without registration")
public class TripShareController {

    private final TripShareService service;

    public TripShareController(TripShareService service) {
        this.service = service;
    }

    @PostMapping("/trips/{id}/share")
    @Operation(summary = "Get the public link of a trip (participants only)")
    public ShareLink share(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.share(id, user.id());
    }

    @GetMapping("/public/trips/{token}")
    @Operation(summary = "Public view of a shared trip (no login, no contact data)")
    public PublicTrip view(@PathVariable String token) {
        return service.publicView(token);
    }
}
