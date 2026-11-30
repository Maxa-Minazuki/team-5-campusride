package kz.campusride.trip;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.PageResponse;
import kz.campusride.geo.GeoPoint;
import kz.campusride.trip.TripDtos.TripResponse;
import kz.campusride.trip.TripDtos.TripSearchRequest;
import kz.campusride.trip.matching.EarliestDepartureStrategy;
import kz.campusride.trip.matching.MatchingContext;
import kz.campusride.trip.matching.MatchingStrategyRegistry;
import kz.campusride.trip.matching.NearestPickupStrategy;
import kz.campusride.trip.matching.RideMatchingStrategy;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trip search: PostGIS filters candidates, then the selected {@link RideMatchingStrategy}
 * orders them.
 */
@Service
public class TripSearchService {

    static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Almaty");
    static final double DEFAULT_RADIUS_KM = 3;
    static final int MAX_CANDIDATES = 200;
    private static final Duration SEARCH_HORIZON = Duration.ofDays(30);
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final double METERS_IN_KM = 1000;

    private final TripRepository tripRepository;
    private final MatchingStrategyRegistry strategies;
    private final UserService userService;
    private final TripMapper mapper;
    private final Clock clock;

    public TripSearchService(TripRepository tripRepository, MatchingStrategyRegistry strategies,
                             UserService userService, TripMapper mapper, Clock clock) {
        this.tripRepository = tripRepository;
        this.strategies = strategies;
        this.userService = userService;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<TripResponse> search(Long viewerId, TripSearchRequest request) {
        GeoPoint origin = point(request.originLat(), request.originLng(), "origin");
        GeoPoint destination = point(request.destinationLat(), request.destinationLng(), "destination");
        RideMatchingStrategy strategy = strategies.get(strategyKey(request.strategy(), origin));
        if (strategy.requiresOrigin() && origin == null) {
            throw new BadRequestException("ORIGIN_REQUIRED", "Strategy '" + strategy.key() + "' needs a pickup point");
        }
        User viewer = userService.require(viewerId);
        List<Trip> candidates = loadCandidates(request, viewerId, origin, destination);
        List<Trip> ranked = strategy.rank(candidates, new MatchingContext(viewer, origin));
        TripMapper.Session session = mapper.session(origin);
        int page = Objects.requireNonNullElse(request.page(), 0);
        int size = Objects.requireNonNullElse(request.size(), DEFAULT_PAGE_SIZE);
        return PageResponse.ofList(ranked.stream().map(session::toResponse).toList(), page, size);
    }

    private List<Trip> loadCandidates(TripSearchRequest request, Long viewerId, GeoPoint origin,
                                      GeoPoint destination) {
        Instant now = clock.instant();
        Instant from = now;
        Instant until = now.plus(SEARCH_HORIZON);
        if (request.date() != null) {
            Instant dayStart = request.date().atStartOfDay(CAMPUS_ZONE).toInstant();
            from = dayStart.isAfter(now) ? dayStart : now;
            until = request.date().plusDays(1).atStartOfDay(CAMPUS_ZONE).toInstant();
        }
        if (!until.isAfter(from)) {
            return List.of();
        }
        double radiusMeters = Objects.requireNonNullElse(request.radiusKm(), DEFAULT_RADIUS_KM) * METERS_IN_KM;
        int minSeats = Objects.requireNonNullElse(request.seats(), 1);
        List<Long> ids = tripRepository.searchOpenTripIds(from, until, viewerId, minSeats,
                origin != null, origin == null ? 0 : origin.lat(), origin == null ? 0 : origin.lng(),
                destination != null, destination == null ? 0 : destination.lat(),
                destination == null ? 0 : destination.lng(), radiusMeters, MAX_CANDIDATES);
        return ids.isEmpty() ? List.of() : tripRepository.findByIdIn(ids);
    }

    private static String strategyKey(String requested, GeoPoint origin) {
        if (requested != null && !requested.isBlank()) {
            return requested.strip();
        }
        return origin != null ? NearestPickupStrategy.KEY : EarliestDepartureStrategy.KEY;
    }

    private static GeoPoint point(Double lat, Double lng, String name) {
        if (lat == null && lng == null) {
            return null;
        }
        if (lat == null || lng == null) {
            throw new BadRequestException("INCOMPLETE_COORDINATES",
                    "Both latitude and longitude of the " + name + " are required");
        }
        return new GeoPoint(lat, lng);
    }
}
