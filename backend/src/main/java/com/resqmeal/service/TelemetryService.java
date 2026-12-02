package com.resqmeal.service;

import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.entity.*;
import com.resqmeal.enums.*;
import com.resqmeal.exception.ResourceNotFoundException;
import com.resqmeal.mapper.EntityMapper;
import com.resqmeal.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TelemetryService {

    private final IotStationRepository iotStationRepository;
    private final SurplusBatchRepository surplusBatchRepository;
    private final DeliveryRouteRepository deliveryRouteRepository;
    private final CourierVehicleRepository courierVehicleRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;
    private final RslEstimationService rslEstimationService;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    @Transactional
    public TelemetryDtos.TelemetryResponse ingestStationTelemetry(TelemetryDtos.TelemetryIngestRequest req) {
        IotStation station = null;
        if (req.getStationCode() != null && !req.getStationCode().isBlank()) {
            station = iotStationRepository.findByStationCode(req.getStationCode()).orElse(null);
            if (station != null) {
                station.setLastHeartbeatAt(Instant.now());
                // Check MQ135/MQ4 baseline drift (>3x baseline without active spoilage or spike)
                if (req.getNh3Ppm() > station.getBaselineNh3Ppm() * 6.0 && req.getTemperatureC() <= 5.0) {
                    station.setCalibrationStatus(CalibrationStatus.DRIFT_WARNING);
                }
                iotStationRepository.save(station);
            }
        }

        SurplusBatch batch = null;
        TelemetryDtos.RslResult rslResult = null;
        if (req.getBatchCode() != null && !req.getBatchCode().isBlank()) {
            batch = surplusBatchRepository.findByBatchCode(req.getBatchCode()).orElse(null);
            if (batch != null) {
                rslResult = rslEstimationService.evaluate(
                        batch.getFoodCategory(), batch.getPrepTimestamp(), Instant.now(),
                        req.getTemperatureC(), req.getHumidityPct(), req.getNh3Ppm(), req.getCh4Ppm());
                batch.setFreshnessTier(rslResult.getFreshnessTier());
                batch.setRslHours(rslResult.getRslHours());
                batch.setThermalExposureEb(rslResult.getThermalExposureEb());
                if (!rslResult.getSafeForHumanConsumption()
                        && (batch.getStatus() == BatchStatus.AVAILABLE_FOR_CLAIM || batch.getStatus() == BatchStatus.LOGGED)) {
                    batch.setStatus(BatchStatus.DIVERTED_BIOWASTE);
                    batch.setBiowasteDestination("Municipal Composting & Anaerobic Digestion Hub");
                }
                surplusBatchRepository.save(batch);
            }
        }

        boolean breach = req.getTemperatureC() > 8.0 && req.getTemperatureC() < 60.0;
        TelemetryReading reading = TelemetryReading.builder()
                .station(station)
                .batch(batch)
                .sourceType(TelemetrySourceType.STATION)
                .temperatureC(req.getTemperatureC())
                .humidityPct(req.getHumidityPct())
                .nh3Ppm(req.getNh3Ppm())
                .ch4Ppm(req.getCh4Ppm())
                .co2Ppm(req.getCo2Ppm() != null ? req.getCo2Ppm() : 420.0)
                .weightKg(req.getWeightKg())
                .protocol(req.getProtocol() != null ? req.getProtocol() : WirelessProtocol.WIFI)
                .thermalBreach(breach)
                .recordedAt(Instant.now())
                .build();
        reading = telemetryReadingRepository.save(reading);

        return mapper.toTelemetryResponse(reading, rslResult);
    }

    @Transactional
    public TelemetryDtos.TelemetryResponse ingestCoolerTelemetry(Long courierUserId, TelemetryDtos.CoolerTelemetryRequest req) {
        DeliveryRoute route = deliveryRouteRepository.findById(req.getRouteId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery route not found"));

        CourierVehicle vehicle = route.getCourier();
        vehicle.setCoolerTempC(req.getTemperatureC());
        if (req.getCurrentLat() != null && req.getCurrentLon() != null) {
            vehicle.setCurrentLat(req.getCurrentLat());
            vehicle.setCurrentLon(req.getCurrentLon());
        }
        courierVehicleRepository.save(vehicle);

        boolean thermalBreach = req.getTemperatureC() > 8.0;
        TelemetryReading reading = TelemetryReading.builder()
                .route(route)
                .sourceType(TelemetrySourceType.COOLER_TRANSIT)
                .temperatureC(req.getTemperatureC())
                .humidityPct(req.getHumidityPct())
                .protocol(WirelessProtocol.CELLULAR)
                .thermalBreach(thermalBreach)
                .recordedAt(Instant.now())
                .build();
        reading = telemetryReadingRepository.save(reading);

        if (thermalBreach) {
            auditLogService.record(courierUserId, UserRole.COURIER.name(), "COLD_CHAIN_BREACH",
                    "DeliveryRoute", route.getId(),
                    String.format("Cooler temperature reached %.1f°C on route %s", req.getTemperatureC(), route.getRouteCode()));
        }

        return mapper.toTelemetryResponse(reading, null);
    }

    @Transactional(readOnly = true)
    public List<TelemetryDtos.TelemetryResponse> getRecentTelemetry() {
        return telemetryReadingRepository.findTop50ByOrderByRecordedAtDesc()
                .stream()
                .map(r -> mapper.toTelemetryResponse(r, null))
                .toList();
    }
}
