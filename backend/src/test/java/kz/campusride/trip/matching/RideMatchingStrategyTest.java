package kz.campusride.trip.matching;

import static kz.campusride.TestFixtures.NOW;
import static kz.campusride.TestFixtures.faculty;
import static kz.campusride.TestFixtures.trip;
import static kz.campusride.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import kz.campusride.common.BadRequestException;
import kz.campusride.geo.GeoPoint;
import kz.campusride.trip.Trip;
import kz.campusride.user.Faculty;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Strategy pattern: ordering of search results")
class RideMatchingStrategyTest {

    private static final GeoPoint NEAR = new GeoPoint(43.2030, 76.8920);
    private static final GeoPoint FAR = new GeoPoint(43.2290, 76.8380);

    private final Faculty it = faculty(1, "IT");
    private final Faculty law = faculty(2, "LAW");
    private Trip lateNearSameFaculty;
    private Trip earlyFarOtherFaculty;
    private User passenger;

    @BeforeEach
    void setUp() {
        lateNearSameFaculty = trip(1, user(10, Role.DRIVER, it), 3, NEAR, NOW.plus(Duration.ofHours(3)));
        earlyFarOtherFaculty = trip(2, user(11, Role.DRIVER, law), 3, FAR, NOW.plus(Duration.ofHours(1)));
        passenger = user(20, Role.PASSENGER, it);
    }

    private List<Trip> candidates() {
        return List.of(lateNearSameFaculty, earlyFarOtherFaculty);
    }

    @Test
    void earliestShouldPutSoonestDepartureFirst() {
        List<Trip> ranked = new EarliestDepartureStrategy().rank(candidates(), new MatchingContext(passenger, null));

        assertThat(ranked).containsExactly(earlyFarOtherFaculty, lateNearSameFaculty);
    }

    @Test
    void nearestShouldPutClosestPickupFirst() {
        List<Trip> ranked = new NearestPickupStrategy().rank(candidates(), new MatchingContext(passenger, NEAR));

        assertThat(ranked).containsExactly(lateNearSameFaculty, earlyFarOtherFaculty);
    }

    @Test
    void nearestShouldRequireOrigin() {
        assertThat(new NearestPickupStrategy().requiresOrigin()).isTrue();
        assertThat(new EarliestDepartureStrategy().requiresOrigin()).isFalse();
    }

    @Test
    void facultyShouldPutDriversFromSameFacultyFirst() {
        List<Trip> ranked = new SameFacultyStrategy().rank(candidates(), new MatchingContext(passenger, null));

        assertThat(ranked).containsExactly(lateNearSameFaculty, earlyFarOtherFaculty);
    }

    @Test
    void facultyShouldFallBackToDepartureTime_whenViewerHasNoFaculty() {
        User noFaculty = user(21, Role.PASSENGER);

        List<Trip> ranked = new SameFacultyStrategy().rank(candidates(), new MatchingContext(noFaculty, null));

        assertThat(ranked).containsExactly(earlyFarOtherFaculty, lateNearSameFaculty);
    }

    @Test
    void registryShouldResolveKnownKeysAndRejectUnknown() {
        MatchingStrategyRegistry registry = new MatchingStrategyRegistry(List.of(
                new EarliestDepartureStrategy(), new NearestPickupStrategy(), new SameFacultyStrategy()));

        assertThat(registry.keys()).containsExactly("earliest", "faculty", "nearest");
        assertThat(registry.get("nearest")).isInstanceOf(NearestPickupStrategy.class);
        assertThatThrownBy(() -> registry.get("cheapest")).isInstanceOf(BadRequestException.class);
    }
}
