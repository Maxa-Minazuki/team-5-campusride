package kz.campusride.vehicle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import kz.campusride.security.AuthUser;
import kz.campusride.vehicle.VehicleDtos.CreateVehicleRequest;
import kz.campusride.vehicle.VehicleDtos.VehicleResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Driver vehicles.
 */
@RestController
@RequestMapping("/api/v1/vehicles")
@PreAuthorize("hasRole('DRIVER')")
@Tag(name = "Vehicles", description = "Driver vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping("/my")
    @Operation(summary = "Active vehicles of the current driver")
    public List<VehicleResponse> my(@AuthenticationPrincipal AuthUser user) {
        return vehicleService.myVehicles(user.id());
    }

    @PostMapping
    @Operation(summary = "Register a vehicle")
    public ResponseEntity<VehicleResponse> create(@AuthenticationPrincipal AuthUser user,
                                                  @Valid @RequestBody CreateVehicleRequest request) {
        VehicleResponse created = vehicleService.create(user.id(), request);
        return ResponseEntity.created(URI.create("/api/v1/vehicles/" + created.id())).body(created);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a vehicle that is not used by an active trip")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        vehicleService.deactivate(user.id(), id);
        return ResponseEntity.noContent().build();
    }
}
