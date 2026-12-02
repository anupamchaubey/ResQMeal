package com.resqmeal.repository;

import com.resqmeal.entity.IotStation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IotStationRepository extends JpaRepository<IotStation, Long> {
    Optional<IotStation> findByStationCode(String stationCode);
    List<IotStation> findByDonorId(Long donorId);
}
