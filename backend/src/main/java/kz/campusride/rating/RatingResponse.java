package kz.campusride.rating;

import java.time.Instant;

/**
 * Rating view.
 *
 * @param id        id
 * @param tripId    trip
 * @param raterId   author id
 * @param raterName author name
 * @param rateeId   rated user id
 * @param score     1-5
 * @param comment   comment
 * @param createdAt time
 */
public record RatingResponse(Long id, Long tripId, Long raterId, String raterName, Long rateeId, int score,
                             String comment, Instant createdAt) {

    static RatingResponse from(Rating r) {
        return new RatingResponse(r.getId(), r.getTrip().getId(), r.getRater().getId(), r.getRater().getFullName(),
                r.getRatee().getId(), r.getScore(), r.getComment(), r.getCreatedAt());
    }
}
