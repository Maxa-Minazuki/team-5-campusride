package kz.campusride.trip;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.geo.GeoPoint;
import kz.campusride.rating.RatingRepository;
import kz.campusride.trip.TripDtos.CreateTripRequest;
import kz.campusride.trip.TripDtos.ParticipantResponse;
import kz.campusride.trip.TripDtos.TripDetailsResponse;
import kz.campusride.trip.TripDtos.TripResponse;
import kz.campusride.trip.TripDtos.Viewer;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import kz.campusride.vehicle.Vehicle;
import kz.campusride.vehicle.VehicleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trip use cases: publishing, viewing and the driver's lifecycle actions.
 */
@Service
public class TripService {

    /** A driver may start the trip at most this long before the planned departure. */
    static final Duration START_WINDOW = Duration.ofHours(1);
    private static final String ROLE_DRIVER = "DRIVER";
    private static final String ROLE_PASSENGER = "PASSENGER";
    private static final Logger log = LoggerFactory.getLogger(TripService.class);

    private final TripRepository tripRepository;
    private final VehicleRepository vehicleRepository;
    private final RatingRepository ratingRepository;
    private final UserService userService;
    private final TripBookings bookings;
    private final TripMapper mapper;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public TripService(TripRepository tripRepository, VehicleRepository vehicleRepository,
                       RatingRepository ratingRepository, UserService userService, TripBookings bookings,
                       TripMapper mapper, ApplicationEventPublisher events, Clock clock) {
        this.tripRepository = tripRepository;
        this.vehicleRepository = vehicleRepository;
        this.ratingRepository = ratingRepository;
        this.userService = userService;
        this.bookings = bookings;
        this.mapper = mapper;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public TripResponse create(Long driverId, CreateTripRequest request) {
        User driver = userService.require(driverId);
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new NotFoundException("VEHICLE_NOT_FOUND", "Vehicle not found"));
        Trip trip = Trip.builder()
                .driver(driver)
                .vehicle(vehicle)
                .from(request.originAddress().strip(), new GeoPoint(request.originLat(), request.originLng()))
                .to(request.destinationAddress().strip(),
                        new GeoPoint(request.destinationLat(), request.destinationLng()))
                .departureTime(request.departureTime())
                .seats(request.seats())
                .pricePerSeat(request.pricePerSeat())
                .notes(request.notes())
                .createdAt(clock.instant())
                .build();
        tripRepository.save(trip);
        log.info("Trip {} published by driver {}", trip.getId(), driverId);
        return mapper.toResponse(trip);
    }

    @Transactional(readOnly = true)
    public TripDetailsResponse details(Long tripId, Long viewerId) {
        Trip trip = tripRepository.findDetailedById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        User viewer = userService.require(viewerId);
        boolean isDriver = trip.isDrivenBy(viewer);
        TripBookings.ViewerBooking booking = bookings.activeBookingOf(tripId, viewerId).orElse(null);
        boolean confirmed = booking != null && "CONFIRMED".equals(booking.status());
        boolean canBook = !isDriver && booking == null && !viewer.isAdmin()
                && trip.acceptsBookings() && !trip.hasDeparted(clock.instant());
        boolean canChat = isDriver || confirmed;
        return new TripDetailsResponse(mapper.toResponse(trip), new Viewer(isDriver, booking, canBook, canChat));
    }

    @Transactional(readOnly = true)
    public Page<TripResponse> myTrips(Long driverId, Pageable pageable) {
        TripMapper.Session session = mapper.session(null);
        return tripRepository.findByDriverIdOrderByDepartureTimeDesc(driverId, pageable).map(session::toResponse);
    }

    @Transactional
    public TripResponse start(Long tripId, Long driverId) {
        Trip trip = lockOwnTrip(tripId, driverId);
        if (clock.instant().isBefore(trip.getDepartureTime().minus(START_WINDOW))) {
            throw new ConflictException("TOO_EARLY_TO_START",
                    "Trip can be started at most " + START_WINDOW.toMinutes() + " minutes before departure");
        }
        // Pending requests can only exist while the trip is OPEN/FULL; for other statuses this is a no-op
        // and trip.start() below rejects the illegal transition.
        bookings.rejectPending(trip);
        trip.start();
        publish(TripEvent.Type.STARTED, trip, bookings.confirmedPassengerIds(tripId));
        return mapper.toResponse(trip);
    }

    @Transactional
    public TripResponse complete(Long tripId, Long driverId) {
        Trip trip = lockOwnTrip(tripId, driverId);
        trip.complete();
        publish(TripEvent.Type.COMPLETED, trip, bookings.confirmedPassengerIds(tripId));
        return mapper.toResponse(trip);
    }

    @Transactional
    public TripResponse cancel(Long tripId, Long driverId) {
        Trip trip = lockOwnTrip(tripId, driverId);
        List<Long> passengers = bookings.confirmedPassengerIds(tripId);
        trip.cancel();
        bookings.cancelAllActive(trip);
        publish(TripEvent.Type.CANCELLED, trip, passengers);
        return mapper.toResponse(trip);
    }

    /**
     * System cancellation of a trip that was never started (see {@link StaleTripExpirer}).
     * Uses the same state transition and events as a cancellation by the driver.
     *
     * @param tripId trip id
     */
    @Transactional
    public void expire(Long tripId) {
        Trip trip = tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        List<Long> passengers = bookings.confirmedPassengerIds(tripId);
        trip.cancel();
        bookings.cancelAllActive(trip);
        publish(TripEvent.Type.CANCELLED, trip, passengers);
    }

    /**
     * Driver and confirmed passengers of a trip, visible only to the participants themselves.
     *
     * @param tripId   trip id
     * @param viewerId current user
     * @return participants with rating flags for the current user
     */
    @Transactional(readOnly = true)
    public List<ParticipantResponse> participants(Long tripId, Long viewerId) {
        Trip trip = tripRepository.findDetailedById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        boolean viewerIsDriver = trip.getDriver().getId().equals(viewerId);
        if (!viewerIsDriver && !bookings.isConfirmedPassenger(tripId, viewerId)) {
            throw new ForbiddenException("NOT_PARTICIPANT", "Only trip participants can see this");
        }
        Set<Long> ratedByMe = ratingRepository.findByTripIdAndRaterId(tripId, viewerId).stream()
                .map(rating -> rating.getRatee().getId())
                .collect(Collectors.toSet());
        boolean completed = trip.getStatus() == TripStatus.COMPLETED;
        List<ParticipantResponse> result = new ArrayList<>();
        User driver = trip.getDriver();
        result.add(participant(driver, ROLE_DRIVER, viewerId, ratedByMe, completed && !viewerIsDriver));
        for (Long passengerId : bookings.confirmedPassengerIds(tripId)) {
            User passenger = userService.require(passengerId);
            result.add(participant(passenger, ROLE_PASSENGER, viewerId, ratedByMe, completed && viewerIsDriver));
        }
        return result;
    }

    // ---- helpers ----

    private ParticipantResponse participant(User user, String tripRole, Long viewerId, Set<Long> ratedByMe,
                                            boolean ratingAllowed) {
        boolean self = user.getId().equals(viewerId);
        boolean rated = ratedByMe.contains(user.getId());
        double rating = ratingRepository.summaryFor(user.getId()).roundedAverage();
        return new ParticipantResponse(user.getId(), user.getFullName(), tripRole, rating, rated,
                ratingAllowed && !self && !rated);
    }

    private Trip lockOwnTrip(Long tripId, Long driverId) {
        Trip trip = tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        if (!trip.getDriver().getId().equals(driverId)) {
            throw new ForbiddenException("NOT_TRIP_DRIVER", "Only the driver of this trip can do this");
        }
        return trip;
    }

    private void publish(TripEvent.Type type, Trip trip, List<Long> passengerIds) {
        log.info("Trip {} -> {}", trip.getId(), trip.getStatus());
        events.publishEvent(new TripEvent(type, trip.getId(), trip.getDriver().getId(),
                trip.getDriver().getFullName(), passengerIds));
    }
}
