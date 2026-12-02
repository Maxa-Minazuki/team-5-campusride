package kz.campusride.admin;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import kz.campusride.booking.BookingRepository;
import kz.campusride.booking.BookingStatus;
import kz.campusride.common.BadRequestException;
import kz.campusride.common.PageResponse;
import kz.campusride.complaint.ComplaintRepository;
import kz.campusride.complaint.ComplaintStatus;
import kz.campusride.rating.RatingRepository;
import kz.campusride.trip.TripRepository;
import kz.campusride.trip.TripStatus;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserRepository;
import kz.campusride.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Administration: platform statistics and blocking accounts.
 */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final UserRepository userRepository;
    private final TripRepository tripRepository;
    private final BookingRepository bookingRepository;
    private final RatingRepository ratingRepository;
    private final ComplaintRepository complaintRepository;
    private final UserService userService;

    public AdminService(UserRepository userRepository, TripRepository tripRepository,
                        BookingRepository bookingRepository, RatingRepository ratingRepository,
                        ComplaintRepository complaintRepository, UserService userService) {
        this.userRepository = userRepository;
        this.tripRepository = tripRepository;
        this.bookingRepository = bookingRepository;
        this.ratingRepository = ratingRepository;
        this.complaintRepository = complaintRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public Stats stats() {
        Map<Role, Long> users = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            users.put(role, userRepository.countByRole(role));
        }
        Map<TripStatus, Long> trips = new EnumMap<>(TripStatus.class);
        for (TripStatus status : TripStatus.values()) {
            trips.put(status, tripRepository.countByStatus(status));
        }
        Map<BookingStatus, Long> bookings = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            bookings.put(status, bookingRepository.countByStatus(status));
        }
        return new Stats(users, trips, bookings, ratingRepository.count(),
                complaintRepository.countByStatus(ComplaintStatus.OPEN));
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUser> users(Pageable pageable) {
        return PageResponse.from(userRepository.findAllByOrderByCreatedAtDesc(pageable), AdminUser::from);
    }

    /**
     * Blocks or unblocks an account. Administrators cannot be blocked, which also
     * prevents an admin from locking themselves out.
     *
     * @param adminId  acting administrator
     * @param userId   target user
     * @param enabled  new state
     * @return updated user
     */
    @Transactional
    public AdminUser setEnabled(Long adminId, Long userId, boolean enabled) {
        User user = userService.require(userId);
        if (user.isAdmin()) {
            throw new BadRequestException("CANNOT_BLOCK_ADMIN", "Administrators cannot be blocked");
        }
        user.setEnabled(enabled);
        log.info("Admin {} set enabled={} for user {}", adminId, enabled, userId);
        return AdminUser.from(user);
    }

    /**
     * Platform counters.
     *
     * @param usersByRole    users per role
     * @param tripsByStatus  trips per status
     * @param bookingsByStatus bookings per status
     * @param ratings        total ratings
     * @param openComplaints complaints waiting for review
     */
    public record Stats(Map<Role, Long> usersByRole, Map<TripStatus, Long> tripsByStatus,
                        Map<BookingStatus, Long> bookingsByStatus, long ratings, long openComplaints) {
    }

    /**
     * User row in the admin table.
     *
     * @param id        id
     * @param email     e-mail
     * @param fullName  name
     * @param role      role
     * @param enabled   whether the account is active
     * @param createdAt registration time
     */
    public record AdminUser(Long id, String email, String fullName, Role role, boolean enabled, Instant createdAt) {

        static AdminUser from(User u) {
            return new AdminUser(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.isEnabled(),
                    u.getCreatedAt());
        }
    }
}
