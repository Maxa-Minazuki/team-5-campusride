package kz.campusride.rating;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;
import kz.campusride.common.ApiException;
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

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    private static final long DRIVER = 1L;
    private static final long PASSENGER = 2L;
    private static final long OTHER_PASSENGER = 3L;
    private static final long STRANGER = 4L;

    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private TripBookings bookings;
    @Mock
    private UserService userService;

    private RatingService service;
    private Trip trip;

    @BeforeEach
    void setUp() {
        service = new RatingService(ratingRepository, tripRepository, bookings, userService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        User driver = user(DRIVER, Role.DRIVER);
        trip = trip(10, driver, 3);
        lenient().when(tripRepository.findDetailedById(10L)).thenReturn(Optional.of(trip));
        lenient().when(bookings.isConfirmedPassenger(10L, PASSENGER)).thenReturn(true);
        lenient().when(bookings.isConfirmedPassenger(10L, OTHER_PASSENGER)).thenReturn(true);
        lenient().when(userService.require(DRIVER)).thenReturn(driver);
        lenient().when(userService.require(PASSENGER)).thenReturn(user(PASSENGER, Role.PASSENGER));
        lenient().when(ratingRepository.save(any(Rating.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void completeTrip() {
        trip.start();
        trip.complete();
    }

    private String codeOf(long raterId, long rateeId, int score) {
        try {
            service.rate(10L, raterId, new RateRequest(rateeId, score, null));
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    @Test
    void shouldRejectRating_beforeTripCompleted() {
        assertThat(codeOf(PASSENGER, DRIVER, 5)).isEqualTo("TRIP_NOT_COMPLETED");
    }

    @Test
    void shouldAllowPassengerToRateDriver() {
        completeTrip();

        RatingResponse response = service.rate(10L, PASSENGER, new RateRequest(DRIVER, 5, "  Great  "));

        assertThat(response.score()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Great");
        assertThat(response.rateeId()).isEqualTo(DRIVER);
    }

    @Test
    void shouldAllowDriverToRatePassenger() {
        completeTrip();

        assertThat(codeOf(DRIVER, PASSENGER, 4)).isNull();
    }

    @Test
    void shouldForbidRating_byNonParticipant() {
        completeTrip();

        assertThat(codeOf(STRANGER, DRIVER, 1)).isEqualTo("NOT_PARTICIPANT");
    }

    @Test
    void shouldRejectSelfRating() {
        completeTrip();

        assertThat(codeOf(DRIVER, DRIVER, 5)).isEqualTo("SELF_RATING");
    }

    @Test
    void shouldRejectPassengerRatingAnotherPassenger() {
        completeTrip();

        assertThat(codeOf(PASSENGER, OTHER_PASSENGER, 5)).isEqualTo("INVALID_RATEE");
    }

    @Test
    void shouldRejectDuplicateRating() {
        completeTrip();
        when(ratingRepository.existsByTripIdAndRaterIdAndRateeId(10L, PASSENGER, DRIVER)).thenReturn(true);

        assertThat(codeOf(PASSENGER, DRIVER, 5)).isEqualTo("ALREADY_RATED");
    }

    @Test
    void shouldRoundAverageToOneDecimal() {
        assertThat(new RatingSummary(4.666, 3L).roundedAverage()).isEqualTo(4.7);
        assertThat(RatingSummary.empty().roundedAverage()).isZero();
    }
}
