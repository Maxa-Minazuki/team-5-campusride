package kz.campusride.trip;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import kz.campusride.common.PageResponse;
import kz.campusride.security.AuthUser;
import kz.campusride.trip.TripDtos.CreateTripRequest;
import kz.campusride.trip.TripDtos.ParticipantResponse;
import kz.campusride.trip.TripDtos.TripDetailsResponse;
import kz.campusride.trip.TripDtos.TripResponse;
import kz.campusride.trip.TripDtos.TripSearchRequest;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trip endpoints.
 */
@RestController
@RequestMapping("/api/v1/trips")
@Tag(name = "Trips", description = "Publishing, searching and driving trips")
public class TripController {

    private final TripService tripService;
    private final TripSearchService searchService;

    public TripController(TripService tripService, TripSearchService searchService) {
        this.tripService = tripService;
        this.searchService = searchService;
    }

    @GetMapping
    @Operation(summary = "Search open trips (PostGIS radius filter + ordering strategy)")
    public PageResponse<TripResponse> search(@AuthenticationPrincipal AuthUser user,
                                             @Valid @ParameterObject TripSearchRequest request) {
        return searchService.search(user.id(), request);
    }

    @PostMapping
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Publish a trip")
    public ResponseEntity<TripResponse> create(@AuthenticationPrincipal AuthUser user,
                                               @Valid @RequestBody CreateTripRequest request) {
        TripResponse created = tripService.create(user.id(), request);
        return ResponseEntity.created(URI.create("/api/v1/trips/" + created.id())).body(created);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Trips published by the current driver")
    public PageResponse<TripResponse> myTrips(@AuthenticationPrincipal AuthUser user,
                                              @ParameterObject Pageable pageable) {
        return PageResponse.from(tripService.myTrips(user.id(), pageable), r -> r);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Trip page with permissions of the current user")
    public TripDetailsResponse details(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tripService.details(id, user.id());
    }

    @GetMapping("/{id}/participants")
    @Operation(summary = "Driver and confirmed passengers (participants only)")
    public List<ParticipantResponse> participants(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tripService.participants(id, user.id());
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Start the trip (OPEN/FULL -> IN_PROGRESS); pending requests are rejected")
    public TripResponse start(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tripService.start(id, user.id());
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Complete the trip (IN_PROGRESS -> COMPLETED)")
    public TripResponse complete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tripService.complete(id, user.id());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Cancel the trip (OPEN/FULL -> CANCELLED); all bookings are cancelled")
    public TripResponse cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tripService.cancel(id, user.id());
    }
}
