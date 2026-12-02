package kz.campusride.complaint;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;
import kz.campusride.common.ApiException;
import kz.campusride.complaint.ComplaintDtos.ComplaintResponse;
import kz.campusride.complaint.ComplaintDtos.CreateComplaintRequest;
import kz.campusride.trip.Trip;
import kz.campusride.trip.TripBookings;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTest {

    private static final long DRIVER = 1L;
    private static final long PASSENGER = 2L;
    private static final long STRANGER = 9L;

    @Mock
    private ComplaintRepository repository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripBookings bookings;
    @Mock
    private UserService userService;
    @Mock
    private ApplicationEventPublisher events;

    private ComplaintService service;
    private User driver;

    @BeforeEach
    void setUp() {
        service = new ComplaintService(repository, tripRepository, bookings, userService, events,
                Clock.fixed(NOW, ZoneOffset.UTC));
        driver = user(DRIVER, Role.DRIVER);
        Trip trip = trip(10, driver, 3);
        lenient().when(tripRepository.findDetailedById(10L)).thenReturn(Optional.of(trip));
        lenient().when(bookings.isConfirmedPassenger(10L, PASSENGER)).thenReturn(true);
        lenient().when(userService.require(DRIVER)).thenReturn(driver);
        lenient().when(userService.require(PASSENGER)).thenReturn(user(PASSENGER, Role.PASSENGER));
        lenient().when(repository.save(any(Complaint.class))).thenAnswer(inv -> {
            Complaint complaint = inv.getArgument(0);
            ReflectionTestUtils.setField(complaint, "id", 77L);
            return complaint;
        });
    }

    private String codeOf(long reporter, long reported) {
        try {
            service.file(10L, reporter, new CreateComplaintRequest(reported, ComplaintReason.RUDE_BEHAVIOUR, null));
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    @Test
    void shouldLetPassengerReportDriver_andNotifyThroughEvent() {
        ComplaintResponse response = service.file(10L, PASSENGER,
                new CreateComplaintRequest(DRIVER, ComplaintReason.UNSAFE_DRIVING, "  Жылдамдықты асырды  "));

        assertThat(response.status()).isEqualTo(ComplaintStatus.OPEN);
        assertThat(response.comment()).isEqualTo("Жылдамдықты асырды");
        assertThat(response.reported().id()).isEqualTo(DRIVER);
        verify(events).publishEvent(any(ComplaintEvent.class));
    }

    @Test
    void shouldRejectStrangers_selfReports_andOutsiders() {
        assertThat(codeOf(STRANGER, DRIVER)).isEqualTo("NOT_PARTICIPANT");
        assertThat(codeOf(PASSENGER, PASSENGER)).isEqualTo("SELF_COMPLAINT");
        assertThat(codeOf(DRIVER, STRANGER)).isEqualTo("REPORTED_NOT_PARTICIPANT");
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateComplaint() {
        when(repository.existsByTripIdAndReporterIdAndReportedId(10L, PASSENGER, DRIVER)).thenReturn(true);

        assertThat(codeOf(PASSENGER, DRIVER)).isEqualTo("ALREADY_REPORTED");
    }

    @Test
    void shouldResolveOnlyOnce() {
        Complaint complaint = new Complaint(trip(10, driver, 3), user(PASSENGER, Role.PASSENGER), driver,
                ComplaintReason.NO_SHOW, null, NOW);
        complaint.resolve(NOW);

        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        try {
            complaint.resolve(NOW);
        } catch (ApiException ex) {
            assertThat(ex.getCode()).isEqualTo("COMPLAINT_ALREADY_RESOLVED");
        }
    }
}
