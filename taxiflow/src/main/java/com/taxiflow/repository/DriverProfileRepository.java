package com.taxiflow.repository;

import com.taxiflow.model.DriverProfile;
import com.taxiflow.model.User;
import com.taxiflow.model.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DriverProfileRepository extends JpaRepository<DriverProfile, Long> {
    Optional<DriverProfile> findByUser(User user);
    List<DriverProfile> findAllByOrderByIdDesc();
    List<DriverProfile> findByOnlineTrueOrderByIdAsc();
    List<DriverProfile> findByVerifiedFalseAndSuspendedFalseOrderByIdDesc();
    long countByOnlineTrue();
    long countByVerifiedFalse();
    long countByVehicleTypeAndOnlineTrue(VehicleType vehicleType);
}
