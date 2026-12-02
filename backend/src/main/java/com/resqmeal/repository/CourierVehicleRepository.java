package com.resqmeal.repository;

import com.resqmeal.entity.CourierVehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourierVehicleRepository extends JpaRepository<CourierVehicle, Long> {
    Optional<CourierVehicle> findByUserId(Long userId);
    List<CourierVehicle> findByAvailableTrue();
}
