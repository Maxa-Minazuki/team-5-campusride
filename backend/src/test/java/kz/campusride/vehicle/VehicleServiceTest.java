package kz.campusride.vehicle;

import static kz.campusride.TestFixtures.user;
import static kz.campusride.TestFixtures.vehicle;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import kz.campusride.common.ApiException;
import kz.campusride.trip.TripRepository;
import kz.campusride.user.Role;
import kz.campusride.user.User;
import kz.campusride.user.UserService;
import kz.campusride.vehicle.VehicleDtos.CreateVehicleRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private UserService userService;
    @InjectMocks
    private VehicleService service;

    private static String codeOf(Runnable action) {
        try {
            action.run();
        } catch (ApiException ex) {
            return ex.getCode();
        }
        return null;
    }

    @Test
    void shouldNormalizePlateNumber() {
        assertThat(VehicleService.normalizePlate("  123  abc 02 ")).isEqualTo("123 ABC 02");
    }

    @Test
    void shouldRejectDuplicatePlate_andPassengers() {
        when(userService.require(1L)).thenReturn(user(1, Role.DRIVER));
        when(userService.require(2L)).thenReturn(user(2, Role.PASSENGER));
        when(vehicleRepository.existsByPlateNumberIgnoreCase("123 ABC 02")).thenReturn(true);
        CreateVehicleRequest request = new CreateVehicleRequest("Toyota", "Camry", "White", "123 abc 02", 4);

        assertThat(codeOf(() -> service.create(1L, request))).isEqualTo("PLATE_TAKEN");
        assertThat(codeOf(() -> service.create(2L, request))).isEqualTo("NOT_A_DRIVER");
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void shouldNotRemoveVehicle_ofAnotherDriverOrUsedByActiveTrip() {
        User owner = user(1, Role.DRIVER);
        Vehicle car = vehicle(5, owner, 4);
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(car));
        when(tripRepository.existsByVehicleIdAndStatusIn(eq(5L), anyCollection())).thenReturn(true);

        assertThat(codeOf(() -> service.deactivate(9L, 5L))).isEqualTo("NOT_VEHICLE_OWNER");
        assertThat(codeOf(() -> service.deactivate(1L, 5L))).isEqualTo("VEHICLE_IN_USE");
        assertThat(car.isActive()).isTrue();
    }

    @Test
    void shouldSoftDeleteVehicle_whenNotUsed() {
        Vehicle car = vehicle(5, user(1, Role.DRIVER), 4);
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(car));

        service.deactivate(1L, 5L);

        assertThat(car.isActive()).isFalse();
    }
}
