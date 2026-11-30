package kz.campusride.rating;

import java.time.Clock;
import java.time.Instant;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.common.PageResponse;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripBookings;
import kz.campusride.trip.TripRepository;
import kz.campusride.trip.TripStatus;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ratings after a completed trip. Rules: only participants rate; passengers rate the
 * driver, the driver rates passengers; nobody rates themselves; one rating per pair per trip.
 */
@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final TripRepository tripRepository;
    private final TripBookings bookings;
    private final UserService userService;
    private final Clock clock;

    public RatingService(RatingRepository ratingRepository, TripRepository tripRepository, TripBookings bookings,
                         UserService userService, Clock clock) {
        this.ratingRepository = ratingRepository;
        this.tripRepository = tripRepository;
        this.bookings = bookings;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional
    public RatingResponse rate(Long tripId, Long raterId, RateRequest request) {
        Trip trip = tripRepository.findDetailedById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        if (trip.getStatus() != TripStatus.COMPLETED) {
            throw new ConflictException("TRIP_NOT_COMPLETED", "Ratings are allowed only after the trip is completed");
        }
        Long rateeId = request.rateeId();
        requireDriverPassengerPair(trip, raterId, rateeId);
        if (ratingRepository.existsByTripIdAndRaterIdAndRateeId(tripId, raterId, rateeId)) {
            throw new ConflictException("ALREADY_RATED", "You have already rated this user for this trip");
        }
        User rater = userService.require(raterId);
        User ratee = userService.require(rateeId);
        Instant now = clock.instant();
        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().strip();
        Rating saved = ratingRepository.save(new Rating(trip, rater, ratee, request.score(), comment, now));
        return RatingResponse.from(saved);
    }

    /** Rater must be a participant and the pair must be driver -&gt; passenger or passenger -&gt; driver. */
    private void requireDriverPassengerPair(Trip trip, Long raterId, Long rateeId) {
        Long driverId = trip.getDriver().getId();
        boolean raterIsDriver = driverId.equals(raterId);
        if (!raterIsDriver && !bookings.isConfirmedPassenger(trip.getId(), raterId)) {
            throw new ForbiddenException("NOT_PARTICIPANT", "Only trip participants can leave ratings");
        }
        if (rateeId.equals(raterId)) {
            throw new BadRequestException("SELF_RATING", "You cannot rate yourself");
        }
        boolean validPair = raterIsDriver
                ? bookings.isConfirmedPassenger(trip.getId(), rateeId)
                : driverId.equals(rateeId);
        if (!validPair) {
            throw new BadRequestException("INVALID_RATEE",
                    "Passengers rate the driver and the driver rates passengers of this trip");
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<RatingResponse> ratingsOf(Long userId, Pageable pageable) {
        userService.require(userId);
        return PageResponse.from(ratingRepository.findByRateeIdOrderByCreatedAtDesc(userId, pageable),
                RatingResponse::from);
    }
}
