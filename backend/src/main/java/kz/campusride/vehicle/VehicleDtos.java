package kz.campusride.vehicle;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request and response bodies of the vehicle endpoints.
 */
public final class VehicleDtos {

    private VehicleDtos() {
    }

    /**
     * New vehicle.
     *
     * @param make        manufacturer
     * @param model       model
     * @param color       color
     * @param plateNumber state registration plate
     * @param seats       passenger seats (without driver)
     */
    public record CreateVehicleRequest(
            @NotBlank @Size(max = 50) String make,
            @NotBlank @Size(max = 50) String model,
            @NotBlank @Size(max = 30) String color,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9 -]{4,15}$", message = "must be 4-15 letters or digits")
            String plateNumber,
            @NotNull @Min(1) @Max(8) Integer seats) {
    }

    /**
     * Vehicle view.
     *
     * @param id          id
     * @param make        manufacturer
     * @param model       model
     * @param color       color
     * @param plateNumber plate number
     * @param seats       passenger seats
     */
    public record VehicleResponse(Long id, String make, String model, String color, String plateNumber, int seats) {

        public static VehicleResponse from(Vehicle v) {
            return new VehicleResponse(v.getId(), v.getMake(), v.getModel(), v.getColor(), v.getPlateNumber(),
                    v.getSeats());
        }
    }
}
