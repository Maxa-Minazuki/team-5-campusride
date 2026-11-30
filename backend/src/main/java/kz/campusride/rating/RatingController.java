package kz.campusride.rating;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.campusride.common.PageResponse;
import kz.campusride.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rating endpoints.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Ratings", description = "Mutual ratings after completed trips")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @PostMapping("/trips/{tripId}/ratings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Rate a participant of a completed trip")
    public RatingResponse rate(@AuthenticationPrincipal AuthUser user, @PathVariable Long tripId,
                               @Valid @RequestBody RateRequest request) {
        return ratingService.rate(tripId, user.id(), request);
    }

    @GetMapping("/users/{userId}/ratings")
    @Operation(summary = "Ratings received by a user")
    public PageResponse<RatingResponse> ofUser(@PathVariable Long userId, @ParameterObject Pageable pageable) {
        return ratingService.ratingsOf(userId, pageable);
    }
}
