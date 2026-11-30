package kz.campusride.rating;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access for {@link Rating}.
 */
public interface RatingRepository extends JpaRepository<Rating, Long> {

    @Query("""
            select new kz.campusride.rating.RatingSummary(coalesce(avg(r.score), 0.0), count(r))
            from Rating r where r.ratee.id = :userId
            """)
    RatingSummary summaryFor(@Param("userId") Long userId);

    boolean existsByTripIdAndRaterIdAndRateeId(Long tripId, Long raterId, Long rateeId);

    List<Rating> findByTripIdAndRaterId(Long tripId, Long raterId);

    @EntityGraph(attributePaths = {"rater", "trip"})
    Page<Rating> findByRateeIdOrderByCreatedAtDesc(Long rateeId, Pageable pageable);
}
