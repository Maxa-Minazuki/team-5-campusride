package kz.campusride.trip;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.rating.RatingRepository;
import kz.campusride.rating.RatingSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * "Share the trip with a friend": a participant gets an unguessable public link that shows
 * where and with whom they ride. The page contains no contact data and no ids.
 */
@Service
public class TripShareService {

    private static final int TOKEN_BYTES = 18;
    private static final String PUBLIC_PATH = "/s/";

    private final TripRepository tripRepository;
    private final TripBookings bookings;
    private final RatingRepository ratingRepository;
    private final SecureRandom random = new SecureRandom();
    private final String publicUrl;

    public TripShareService(TripRepository tripRepository, TripBookings bookings, RatingRepository ratingRepository,
                            CampusRideProperties properties) {
        this.tripRepository = tripRepository;
        this.bookings = bookings;
        this.ratingRepository = ratingRepository;
        this.publicUrl = properties.publicUrl();
    }

    /**
     * Returns the share link of a trip, creating it on first request.
     *
     * @param tripId trip
     * @param userId caller, must be the driver or a confirmed passenger
     * @return link data
     */
    @Transactional
    public ShareLink share(Long tripId, Long userId) {
        Trip trip = tripRepository.findDetailedById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip not found"));
        boolean participant = trip.getDriver().getId().equals(userId) || bookings.isConfirmedPassenger(tripId, userId);
        if (!participant) {
            throw new ForbiddenException("NOT_PARTICIPANT", "Only trip participants can share the trip");
        }
        String token = trip.shareToken(this::newToken);
        return new ShareLink(token, publicUrl + PUBLIC_PATH + token);
    }

    @Transactional(readOnly = true)
    public PublicTrip publicView(String token) {
        Trip trip = tripRepository.findDetailedByShareToken(token)
                .orElseThrow(() -> new NotFoundException("SHARE_NOT_FOUND", "Link is invalid"));
        RatingSummary rating = ratingRepository.summaryFor(trip.getDriver().getId());
        return new PublicTrip(trip.getOriginAddress(), trip.origin().lat(), trip.origin().lng(),
                trip.getDestinationAddress(), trip.destination().lat(), trip.destination().lng(),
                trip.getDepartureTime(), trip.getStatus(), trip.getDriver().getFullName(), rating.roundedAverage(),
                trip.getVehicle().getMake() + " " + trip.getVehicle().getModel(), trip.getVehicle().getColor(),
                trip.getVehicle().getPlateNumber(), trip.getTotalSeats() - trip.getAvailableSeats());
    }

    private String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Share link.
     *
     * @param token public token
     * @param url   full address to send to a friend
     */
    public record ShareLink(String token, String url) {
    }

    /**
     * What a friend sees by the link.
     *
     * @param originAddress      start
     * @param originLat          start latitude
     * @param originLng          start longitude
     * @param destinationAddress destination
     * @param destinationLat     destination latitude
     * @param destinationLng     destination longitude
     * @param departureTime      departure
     * @param status             trip status
     * @param driverName         driver name
     * @param driverRating       driver rating
     * @param vehicle            make and model
     * @param vehicleColor       color
     * @param plateNumber        plate number
     * @param seatsTaken         seats taken
     */
    public record PublicTrip(String originAddress, double originLat, double originLng, String destinationAddress,
                             double destinationLat, double destinationLng, Instant departureTime, TripStatus status,
                             String driverName, double driverRating, String vehicle, String vehicleColor,
                             String plateNumber, int seatsTaken) {
    }
}
