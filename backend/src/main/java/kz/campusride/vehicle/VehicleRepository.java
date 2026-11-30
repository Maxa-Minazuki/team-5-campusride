package kz.campusride.vehicle;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Data access for {@link Vehicle}.
 */
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByOwnerIdAndActiveTrueOrderByCreatedAtDesc(Long ownerId);

    boolean existsByPlateNumberIgnoreCase(String plateNumber);
}
