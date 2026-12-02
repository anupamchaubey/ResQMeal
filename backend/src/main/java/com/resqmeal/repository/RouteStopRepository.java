package com.resqmeal.repository;

import com.resqmeal.entity.RouteStop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RouteStopRepository extends JpaRepository<RouteStop, Long> {
    List<RouteStop> findByRouteIdOrderByStopOrderAsc(Long routeId);
    Optional<RouteStop> findByBatchIdAndStopType(Long batchId, com.resqmeal.enums.StopType stopType);
}
