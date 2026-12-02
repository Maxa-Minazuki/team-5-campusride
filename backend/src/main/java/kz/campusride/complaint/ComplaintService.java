package kz.campusride.complaint;

import java.time.Clock;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.common.PageResponse;
import kz.campusride.complaint.ComplaintDtos.ComplaintResponse;
import kz.campusride.complaint.ComplaintDtos.CreateComplaintRequest;
import kz.campusride.complaint.ComplaintDtos.Person;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripBookings;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Complaints about trip participants. Only people who actually shared the trip (driver and
 * confirmed passengers) can complain, and only about each other — so strangers cannot
 * flood someone's record.
 */
@Service
public class ComplaintService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);

    private final ComplaintRepository repository;
    private final TripRepository tripRepository;
    private final TripBookings bookings;
    private final UserService userService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ComplaintService(ComplaintRepository repository, TripRepository tripRepository, TripBookings bookings,
                            UserService userService, ApplicationEventPublisher events, Clock clock) {
        this.repository = repository;
        this.tripRepository = tripRepository;
        this.bookings = bookings;
        this.userService = userService;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ComplaintResponse file(Long tripId, Long reporterId, CreateComplaintRequest request) {
        Trip trip = tripRepository.findDetailedById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        if (!isParticipant(trip, reporterId)) {
            throw new ForbiddenException("NOT_PARTICIPANT", "Only trip participants can file complaints");
        }
        Long reportedId = request.reportedId();
        if (reportedId.equals(reporterId)) {
            throw new BadRequestException("SELF_COMPLAINT", "You cannot complain about yourself");
        }
        if (!isParticipant(trip, reportedId)) {
            throw new BadRequestException("REPORTED_NOT_PARTICIPANT", "The reported user is not in this trip");
        }
        if (repository.existsByTripIdAndReporterIdAndReportedId(tripId, reporterId, reportedId)) {
            throw new ConflictException("ALREADY_REPORTED", "You have already reported this user for this trip");
        }
        User reporter = userService.require(reporterId);
        User reported = userService.require(reportedId);
        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().strip();
        Complaint saved = repository.save(
                new Complaint(trip, reporter, reported, request.reason(), comment, clock.instant()));
        log.info("Complaint {} filed on trip {} ({})", saved.getId(), tripId, request.reason());
        events.publishEvent(new ComplaintEvent(saved.getId(), tripId, reported.getFullName()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintResponse> list(ComplaintStatus status, Pageable pageable) {
        return PageResponse.from(repository.findByStatusOrderByCreatedAtDesc(status, pageable), this::toResponse);
    }

    @Transactional
    public ComplaintResponse resolve(Long complaintId) {
        Complaint complaint = repository.findWithPeopleById(complaintId)
                .orElseThrow(() -> new NotFoundException("COMPLAINT_NOT_FOUND", "Complaint not found"));
        complaint.resolve(clock.instant());
        return toResponse(complaint);
    }

    private boolean isParticipant(Trip trip, Long userId) {
        return trip.getDriver().getId().equals(userId) || bookings.isConfirmedPassenger(trip.getId(), userId);
    }

    private ComplaintResponse toResponse(Complaint c) {
        long received = repository.countByReportedId(c.getReported().getId());
        return new ComplaintResponse(c.getId(), c.getTrip().getId(), Person.of(c.getReporter(), null),
                Person.of(c.getReported(), received), c.getReason(), c.getComment(), c.getStatus(),
                c.getCreatedAt(), c.getResolvedAt());
    }
}
