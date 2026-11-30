package kz.campusride.trip.matching;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import kz.campusride.trip.Trip;
import kz.campusride.user.Faculty;
import org.springframework.stereotype.Component;

/**
 * Drivers from the passenger's own faculty first (people who share a schedule and feel
 * safer together), then by departure time.
 */
@Component
public class SameFacultyStrategy implements RideMatchingStrategy {

    public static final String KEY = "faculty";

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public List<Trip> rank(List<Trip> candidates, MatchingContext context) {
        Long viewerFaculty = facultyId(context.viewer().getFaculty());
        Comparator<Trip> sameFacultyFirst = Comparator.comparing(
                trip -> !sameFaculty(viewerFaculty, trip));
        return candidates.stream()
                .sorted(sameFacultyFirst.thenComparing(Trip::getDepartureTime).thenComparing(Trip::getId))
                .toList();
    }

    private static boolean sameFaculty(Long viewerFaculty, Trip trip) {
        return viewerFaculty != null && Objects.equals(viewerFaculty, facultyId(trip.getDriver().getFaculty()));
    }

    private static Long facultyId(Faculty faculty) {
        return faculty == null ? null : faculty.getId();
    }
}
