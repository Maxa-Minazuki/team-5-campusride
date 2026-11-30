package kz.campusride.booking;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access for {@link Booking}.
 */
public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("select b.trip.id from Booking b where b.id = :bookingId")
    Optional<Long> findTripIdById(@Param("bookingId") Long bookingId);

    @EntityGraph(attributePaths = "passenger")
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findWithPassengerById(@Param("id") Long id);

    boolean existsByTripIdAndPassengerIdAndStatusIn(Long tripId, Long passengerId,
                                                    Collection<BookingStatus> statuses);

    Optional<Booking> findFirstByTripIdAndPassengerIdAndStatusIn(Long tripId, Long passengerId,
                                                                 Collection<BookingStatus> statuses);

    @EntityGraph(attributePaths = "passenger")
    List<Booking> findByTripIdAndStatusIn(Long tripId, Collection<BookingStatus> statuses);

    @EntityGraph(attributePaths = {"passenger", "passenger.faculty"})
    List<Booking> findByTripIdOrderByCreatedAtAsc(Long tripId);

    @EntityGraph(attributePaths = {"trip", "trip.driver", "trip.vehicle"})
    Page<Booking> findByPassengerIdOrderByCreatedAtDesc(Long passengerId, Pageable pageable);

    long countByStatus(BookingStatus status);
}
