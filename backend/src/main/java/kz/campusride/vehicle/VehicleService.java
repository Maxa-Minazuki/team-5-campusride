package kz.campusride.vehicle;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import kz.campusride.common.ConflictException;
import kz.campusride.common.ForbiddenException;
import kz.campusride.common.NotFoundException;
import kz.campusride.trip.TripRepository;
import kz.campusride.trip.TripStatus;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import kz.campusride.vehicle.VehicleDtos.CreateVehicleRequest;
import kz.campusride.vehicle.VehicleDtos.VehicleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vehicles of the current driver.
 */
@Service
public class VehicleService {

    private static final EnumSet<TripStatus> ACTIVE_TRIP_STATUSES =
            EnumSet.of(TripStatus.OPEN, TripStatus.FULL, TripStatus.IN_PROGRESS);

    private final VehicleRepository vehicleRepository;
    private final TripRepository tripRepository;
    private final UserService userService;

    public VehicleService(VehicleRepository vehicleRepository, TripRepository tripRepository,
                          UserService userService) {
        this.vehicleRepository = vehicleRepository;
        this.tripRepository = tripRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> myVehicles(Long userId) {
        return vehicleRepository.findByOwnerIdAndActiveTrueOrderByCreatedAtDesc(userId).stream()
                .map(VehicleResponse::from)
                .toList();
    }

    @Transactional
    public VehicleResponse create(Long userId, CreateVehicleRequest request) {
        User owner = userService.require(userId);
        if (!owner.isDriver()) {
            throw new ForbiddenException("NOT_A_DRIVER", "Only drivers can add vehicles");
        }
        String plate = normalizePlate(request.plateNumber());
        if (vehicleRepository.existsByPlateNumberIgnoreCase(plate)) {
            throw new ConflictException("PLATE_TAKEN", "Vehicle with this plate number is already registered");
        }
        Vehicle vehicle = new Vehicle(owner, request.make().strip(), request.model().strip(),
                request.color().strip(), plate, request.seats());
        return VehicleResponse.from(vehicleRepository.save(vehicle));
    }

    /**
     * Hides a vehicle. Vehicles are soft-deleted because finished trips still reference them.
     *
     * @param userId    caller id
     * @param vehicleId vehicle id
     */
    @Transactional
    public void deactivate(Long userId, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .filter(Vehicle::isActive)
                .orElseThrow(() -> new NotFoundException("VEHICLE_NOT_FOUND", "Vehicle not found"));
        if (!vehicle.getOwner().getId().equals(userId)) {
            throw new ForbiddenException("NOT_VEHICLE_OWNER", "This is not your vehicle");
        }
        if (tripRepository.existsByVehicleIdAndStatusIn(vehicleId, ACTIVE_TRIP_STATUSES)) {
            throw new ConflictException("VEHICLE_IN_USE", "Vehicle is used by an active trip");
        }
        vehicle.deactivate();
    }

    static String normalizePlate(String plate) {
        return plate.strip().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }
}
