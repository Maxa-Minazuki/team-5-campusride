package kz.campusride.trip;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import kz.campusride.user.dto.UserDtos.FacultyResponse;

/**
 * Request and response bodies of the trip endpoints.
 */
public final class TripDtos {

    private TripDtos() {
    }

    /**
     * New trip published by a driver.
     *
     * @param vehicleId          driver's vehicle
     * @param originAddress      start address
     * @param originLat          start latitude
     * @param originLng          start longitude
     * @param destinationAddress destination address
     * @param destinationLat     destination latitude
     * @param destinationLng     destination longitude
     * @param departureTime      departure moment (ISO-8601, UTC)
     * @param seats              offered seats
     * @param pricePerSeat       price per seat in tenge
     * @param notes              optional comment
     */
    public record CreateTripRequest(
            @NotNull Long vehicleId,
            @NotBlank @Size(max = 255) String originAddress,
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double originLat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double originLng,
            @NotBlank @Size(max = 255) String destinationAddress,
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double destinationLat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double destinationLng,
            @NotNull @Future Instant departureTime,
            @NotNull @Min(1) @Max(8) Integer seats,
            @NotNull @Min(0) @Max(100_000) Integer pricePerSeat,
            @Size(max = 500) String notes) {
    }

    /**
     * Search filters. Coordinates of a point must be given together.
     *
     * @param originLat      pickup latitude
     * @param originLng      pickup longitude
     * @param destinationLat destination latitude
     * @param destinationLng destination longitude
     * @param radiusKm       search radius around each point, 0.5-50 km (default 3)
     * @param date           departure date in Almaty time zone
     * @param seats          minimum free seats (default 1)
     * @param strategy       ordering: earliest, nearest or faculty
     * @param page           zero-based page
     * @param size           page size, 1-50
     */
    public record TripSearchRequest(
            @DecimalMin("-90") @DecimalMax("90") Double originLat,
            @DecimalMin("-180") @DecimalMax("180") Double originLng,
            @DecimalMin("-90") @DecimalMax("90") Double destinationLat,
            @DecimalMin("-180") @DecimalMax("180") Double destinationLng,
            @DecimalMin("0.5") @DecimalMax("50") Double radiusKm,
            LocalDate date,
            @Min(1) @Max(8) Integer seats,
            String strategy,
            @Min(0) Integer page,
            @Min(1) @Max(50) Integer size) {
    }

    /**
     * Address with coordinates.
     *
     * @param address human-readable address
     * @param lat     latitude
     * @param lng     longitude
     */
    public record Place(String address, double lat, double lng) {
    }

    /**
     * Driver card.
     *
     * @param id          id
     * @param fullName    name
     * @param faculty     faculty
     * @param rating      average rating
     * @param ratingCount ratings received
     */
    public record DriverInfo(Long id, String fullName, FacultyResponse faculty, double rating, long ratingCount) {
    }

    /**
     * Vehicle card.
     *
     * @param make        manufacturer
     * @param model       model
     * @param color       color
     * @param plateNumber plate number
     */
    public record VehicleInfo(String make, String model, String color, String plateNumber) {
    }

    /**
     * Trip view.
     *
     * @param id             id
     * @param driver         driver
     * @param vehicle        vehicle
     * @param origin         start
     * @param destination    destination
     * @param departureTime  departure
     * @param totalSeats     offered seats
     * @param availableSeats free seats
     * @param pricePerSeat   price per seat, tenge
     * @param notes          comment
     * @param status         status
     * @param distanceMeters distance from the searcher's pickup point, only in search results
     */
    public record TripResponse(Long id, DriverInfo driver, VehicleInfo vehicle, Place origin, Place destination,
                               Instant departureTime, int totalSeats, int availableSeats, int pricePerSeat,
                               String notes, TripStatus status, Long distanceMeters) {
    }

    /**
     * What the current user can do with the trip.
     *
     * @param driver  viewer is the driver
     * @param booking viewer's active booking, if any
     * @param canBook viewer can request a seat now
     * @param canChat viewer is a chat participant
     */
    public record Viewer(boolean driver, TripBookings.ViewerBooking booking, boolean canBook, boolean canChat) {
    }

    /**
     * Trip page.
     *
     * @param trip   trip
     * @param viewer permissions of the current user
     */
    public record TripDetailsResponse(TripResponse trip, Viewer viewer) {
    }

    /**
     * Participant shown on the rating screen.
     *
     * @param id          user id
     * @param fullName    name
     * @param tripRole    DRIVER or PASSENGER inside this trip
     * @param rating      average rating
     * @param ratedByMe   whether the current user has already rated this participant for this trip
     * @param canBeRated  whether the current user is allowed to rate this participant
     */
    public record ParticipantResponse(Long id, String fullName, String tripRole, double rating,
                                      boolean ratedByMe, boolean canBeRated) {
    }
}
