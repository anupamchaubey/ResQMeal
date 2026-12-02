package com.resqmeal.repository;

import com.resqmeal.entity.TelemetryReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TelemetryReadingRepository extends JpaRepository<TelemetryReading, Long> {
    List<TelemetryReading> findByBatchIdOrderByRecordedAtDesc(Long batchId);
    List<TelemetryReading> findByRouteIdOrderByRecordedAtDesc(Long routeId);
    List<TelemetryReading> findTop50ByOrderByRecordedAtDesc();
}
