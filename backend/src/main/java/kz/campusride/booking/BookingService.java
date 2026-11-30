package kz.campusride.booking;

import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripBookings;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Booking use cases. Every state-changing operation first locks the trip row, so
 * concurrent requests on the same trip (two passengers taking the last seat, a driver
 * confirming while the passenger cancels) are executed one after another.
 */
@Service
public class BookingService implements TripBookings {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final EnumSet<BookingStatus> ACTIVE = EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookingRepository;
    private final TripRepository tripRepository;
    private final UserService userService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, TripRepository tripRepository,
                          UserService userService, ApplicationEventPublisher events, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.tripRepository = tripRepository;
        this.userService = userService;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Booking create(Long tripId, Long passengerId, int seats) {
        User passenger = userService.require(passengerId);
        Trip trip = lockTrip(tripId);
        if (trip.isDrivenBy(passenger)) {
            throw new BadRequestException("OWN_TRIP", "You cannot book your own trip");
        }
        if (trip.hasDeparted(clock.instant())) {
            throw new ConflictException("TRIP_DEPARTED", "Trip has already departed");
        }
        if (bookingRepository.existsByTripIdAndPassengerIdAndStatusIn(tripId, passengerId, ACTIVE)) {
            throw new ConflictException("ALREADY_BOOKED", "You already have an active booking for this trip");
        }
        trip.reserveSeats(seats);
        Booking booking = bookingRepository.save(new Booking(trip, passenger, seats, clock.instant()));
        log.info("Booking {} created: trip={}, passenger={}, seats={}", booking.getId(), tripId, passengerId, seats);
        events.publishEvent(BookingEvent.of(BookingEvent.Type.REQUESTED, booking, false));
        return booking;
    }

    @Transactional
    public Booking confirm(Long bookingId, Long driverId) {
        return driverDecision(bookingId, driverId, booking -> booking.confirm(), BookingEvent.Type.CONFIRMED);
    }

    @Transactional
    public Booking reject(Long bookingId, Long driverId) {
        return driverDecision(bookingId, driverId, booking -> {
            booking.reject();
            booking.getTrip().releaseSeats(booking.getSeats());
        }, BookingEvent.Type.REJECTED);
    }

    @Transactional
    public Booking cancel(Long bookingId, Long passengerId) {
        Trip trip = lockTripOfBooking(bookingId);
        Booking booking = loadBooking(bookingId);
        if (!booking.getPassenger().getId().equals(passengerId)) {
            throw new ForbiddenException("NOT_BOOKING_OWNER", "This is not your booking");
        }
        requireEditable(trip);
        boolean wasConfirmed = booking.getStatus() == BookingStatus.CONFIRMED;
        booking.cancel();
        trip.releaseSeats(booking.getSeats());
        events.publishEvent(BookingEvent.of(BookingEvent.Type.CANCELLED_BY_PASSENGER, booking, wasConfirmed));
        return booking;
    }

    @Transactional(readOnly = true)
    public Page<Booking> myBookings(Long passengerId, Pageable pageable) {
        return bookingRepository.findByPassengerIdOrderByCreatedAtDesc(passengerId, pageable);
    }

    @Transactional(readOnly = true)
    public List<Booking> bookingsOfTrip(Long tripId, Long driverId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        if (!trip.getDriver().getId().equals(driverId)) {
            throw new ForbiddenException("NOT_TRIP_DRIVER", "Only the driver can see booking requests");
        }
        return bookingRepository.findByTripIdOrderByCreatedAtAsc(tripId);
    }

    // ---- TripBookings port, used by the trip module ----

    @Override
    public void rejectPending(Trip trip) {
        for (Booking booking : bookingRepository.findByTripIdAndStatusIn(trip.getId(),
                EnumSet.of(BookingStatus.PENDING))) {
            booking.reject();
            trip.releaseSeats(booking.getSeats());
            events.publishEvent(BookingEvent.of(BookingEvent.Type.REJECTED, booking, false));
        }
    }

    @Override
    public void cancelAllActive(Trip trip) {
        for (Booking booking : bookingRepository.findByTripIdAndStatusIn(trip.getId(), ACTIVE)) {
            boolean wasConfirmed = booking.getStatus() == BookingStatus.CONFIRMED;
            booking.cancel();
            events.publishEvent(BookingEvent.of(BookingEvent.Type.CANCELLED_WITH_TRIP, booking, wasConfirmed));
        }
    }

    @Override
    public List<Long> confirmedPassengerIds(Long tripId) {
        return bookingRepository.findByTripIdAndStatusIn(tripId, EnumSet.of(BookingStatus.CONFIRMED)).stream()
                .map(booking -> booking.getPassenger().getId())
                .toList();
    }

    @Override
    public boolean isConfirmedPassenger(Long tripId, Long userId) {
        return bookingRepository.existsByTripIdAndPassengerIdAndStatusIn(tripId, userId,
                EnumSet.of(BookingStatus.CONFIRMED));
    }

    @Override
    public Optional<ViewerBooking> activeBookingOf(Long tripId, Long userId) {
        return bookingRepository.findFirstByTripIdAndPassengerIdAndStatusIn(tripId, userId, ACTIVE)
                .map(b -> new ViewerBooking(b.getId(), b.getStatus().name(), b.getSeats()));
    }

    // ---- helpers ----

    private Booking driverDecision(Long bookingId, Long driverId, Consumer<Booking> action, BookingEvent.Type type) {
        Trip trip = lockTripOfBooking(bookingId);
        if (!trip.getDriver().getId().equals(driverId)) {
            throw new ForbiddenException("NOT_TRIP_DRIVER", "Only the driver of this trip can do this");
        }
        requireEditable(trip);
        Booking booking = loadBooking(bookingId);
        action.accept(booking);
        events.publishEvent(BookingEvent.of(type, booking, false));
        return booking;
    }

    private Trip lockTripOfBooking(Long bookingId) {
        Long tripId = bookingRepository.findTripIdById(bookingId)
                .orElseThrow(() -> new NotFoundException("BOOKING_NOT_FOUND", "Booking not found"));
        return lockTrip(tripId);
    }

    /** Loaded after the trip lock is held, so the status read here is current. */
    private Booking loadBooking(Long bookingId) {
        return bookingRepository.findWithPassengerById(bookingId)
                .orElseThrow(() -> new NotFoundException("BOOKING_NOT_FOUND", "Booking not found"));
    }

    private Trip lockTrip(Long tripId) {
        return tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
    }

    private static void requireEditable(Trip trip) {
        if (!trip.areBookingsEditable()) {
            throw new ConflictException("TRIP_NOT_EDITABLE",
                    "Bookings can no longer be changed for a trip in status " + trip.getStatus());
        }
    }
}
