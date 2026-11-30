package kz.campusride.trip;

import java.util.HashMap;
import java.util.Map;
import kz.campusride.geo.GeoPoint;
import kz.campusride.rating.RatingRepository;
import kz.campusride.rating.RatingSummary;
import kz.campusride.trip.TripDtos.DriverInfo;
import kz.campusride.trip.TripDtos.Place;
import kz.campusride.trip.TripDtos.TripResponse;
import kz.campusride.trip.TripDtos.VehicleInfo;
import kz.campusride.user.User;
import kz.campusride.user.UserMapper;
import kz.campusride.vehicle.Vehicle;
import org.springframework.stereotype.Component;

/**
 * Converts trips into API views.
 */
@Component
public class TripMapper {

    private final RatingRepository ratingRepository;

    public TripMapper(RatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    /**
     * Creates a mapper bound to one request that caches driver ratings, so a page with
     * several trips of the same driver does not query the rating twice.
     *
     * @param searchOrigin pickup point to compute distances from, may be null
     * @return per-request mapper
     */
    public Session session(GeoPoint searchOrigin) {
        return new Session(searchOrigin);
    }

    public TripResponse toResponse(Trip trip) {
        return session(null).toResponse(trip);
    }

    /**
     * Mapper with a rating cache for a single request.
     */
    public final class Session {

        private final GeoPoint searchOrigin;
        private final Map<Long, RatingSummary> ratings = new HashMap<>();

        private Session(GeoPoint searchOrigin) {
            this.searchOrigin = searchOrigin;
        }

        public TripResponse toResponse(Trip trip) {
            Long distance = searchOrigin == null ? null
                    : Math.round(trip.origin().distanceMetersTo(searchOrigin));
            return new TripResponse(trip.getId(), driver(trip.getDriver()), vehicle(trip.getVehicle()),
                    new Place(trip.getOriginAddress(), trip.origin().lat(), trip.origin().lng()),
                    new Place(trip.getDestinationAddress(), trip.destination().lat(), trip.destination().lng()),
                    trip.getDepartureTime(), trip.getTotalSeats(), trip.getAvailableSeats(),
                    trip.getPricePerSeat(), trip.getNotes(), trip.getStatus(), distance);
        }

        private DriverInfo driver(User driver) {
            RatingSummary rating = ratings.computeIfAbsent(driver.getId(), ratingRepository::summaryFor);
            return new DriverInfo(driver.getId(), driver.getFullName(), UserMapper.toFaculty(driver.getFaculty()),
                    rating.roundedAverage(), rating.safeCount());
        }

        private VehicleInfo vehicle(Vehicle v) {
            return new VehicleInfo(v.getMake(), v.getModel(), v.getColor(), v.getPlateNumber());
        }
    }
}
