package kz.campusride.admin;

import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import kz.campusride.booking.BookingRepository;
import kz.campusride.common.BadRequestException;
import kz.campusride.complaint.ComplaintRepository;
import kz.campusride.rating.RatingRepository;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserRepository;
import kz.campusride.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private ComplaintRepository complaintRepository;
    @Mock
    private UserService userService;
    @InjectMocks
    private AdminService service;

    @Test
    void shouldBlockAndUnblockRegularUser() {
        User student = user(2, Role.PASSENGER);
        when(userService.require(2L)).thenReturn(student);

        assertThat(service.setEnabled(1L, 2L, false).enabled()).isFalse();
        assertThat(service.setEnabled(1L, 2L, true).enabled()).isTrue();
    }

    @Test
    void shouldNeverBlockAdministrators_includingSelf() {
        when(userService.require(1L)).thenReturn(user(1, Role.ADMIN));

        assertThatThrownBy(() -> service.setEnabled(1L, 1L, false)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void shouldCountEveryRoleAndStatus() {
        lenient().when(userRepository.countByRole(Role.DRIVER)).thenReturn(3L);
        when(ratingRepository.count()).thenReturn(4L);

        AdminService.Stats stats = service.stats();

        assertThat(stats.usersByRole()).containsEntry(Role.DRIVER, 3L).containsEntry(Role.ADMIN, 0L);
        assertThat(stats.tripsByStatus()).hasSize(5);
        assertThat(stats.ratings()).isEqualTo(4);
    }
}
