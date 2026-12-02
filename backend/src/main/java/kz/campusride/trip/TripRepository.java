package kz.campusride.trip;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access for {@link Trip}. Geo filtering is done by PostGIS on indexed geography columns.
 */
public interface TripRepository extends JpaRepository<Trip, Long> {

    /**
     * Loads a trip with a row lock so concurrent bookings of the same trip are serialised.
     *
     * @param id trip id
     * @return locked trip
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id")
    Optional<Trip> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"driver", "driver.faculty", "vehicle"})
    @Query("select t from Trip t where t.id = :id")
    Optional<Trip> findDetailedById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"driver", "driver.faculty", "vehicle"})
    List<Trip> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = {"driver", "vehicle"})
    Optional<Trip> findDetailedByShareToken(String shareToken);

    @EntityGraph(attributePaths = {"driver", "vehicle"})
    Page<Trip> findByDriverIdOrderByDepartureTimeDesc(Long driverId, Pageable pageable);

    boolean existsByVehicleIdAndStatusIn(Long vehicleId, Collection<TripStatus> statuses);

    long countByStatus(TripStatus status);

    @Query("select t.id from Trip t where t.status in :statuses and t.departureTime < :before")
    List<Long> findIdsByStatusInAndDepartureBefore(@Param("statuses") Collection<TripStatus> statuses,
                                                   @Param("before") Instant before);

    /**
     * Ids of open future trips, optionally near an origin and/or a destination.
     * When a "has" flag is false the related coordinates are ignored. The long parameter
     * list mirrors the bind variables of the native query; callers use TripSearchService.
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    @Query(value = """
            SELECT t.id FROM trips t
            WHERE t.status = 'OPEN'
              AND t.departure_time > :from AND t.departure_time < :until
              AND t.driver_id <> :viewerId
              AND t.available_seats >= :minSeats
              AND (NOT :hasOrigin OR ST_DWithin(t.origin_point,
                    ST_SetSRID(ST_MakePoint(:originLng, :originLat), 4326)::geography, :radius))
              AND (NOT :hasDestination OR ST_DWithin(t.destination_point,
                    ST_SetSRID(ST_MakePoint(:destinationLng, :destinationLat), 4326)::geography, :radius))
            ORDER BY t.departure_time
            LIMIT :limit
            """, nativeQuery = true)
    List<Long> searchOpenTripIds(@Param("from") Instant from,
                                 @Param("until") Instant until,
                                 @Param("viewerId") long viewerId,
                                 @Param("minSeats") int minSeats,
                                 @Param("hasOrigin") boolean hasOrigin,
                                 @Param("originLat") double originLat,
                                 @Param("originLng") double originLng,
                                 @Param("hasDestination") boolean hasDestination,
                                 @Param("destinationLat") double destinationLat,
                                 @Param("destinationLng") double destinationLng,
                                 @Param("radius") double radiusMeters,
                                 @Param("limit") int limit);
}
