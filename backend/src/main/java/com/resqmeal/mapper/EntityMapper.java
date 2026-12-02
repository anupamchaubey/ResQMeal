package com.resqmeal.mapper;

import com.resqmeal.dto.*;
import com.resqmeal.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EntityMapper {

    public BatchDtos.BatchResponse toBatchResponse(SurplusBatch batch, List<BatchMatch> matches) {
        return BatchDtos.BatchResponse.builder()
                .id(batch.getId())
                .batchCode(batch.getBatchCode())
                .qrToken(batch.getQrToken())
                .donorId(batch.getDonor().getId())
                .donorName(batch.getDonor().getOrganizationName())
                .donorAddress(batch.getDonor().getAddress())
                .title(batch.getTitle())
                .foodCategory(batch.getFoodCategory())
                .massKg(batch.getMassKg())
                .allergens(batch.getAllergens())
                .dietaryTags(batch.getDietaryTags())
                .prepTimestamp(batch.getPrepTimestamp())
                .status(batch.getStatus())
                .freshnessTier(batch.getFreshnessTier())
                .rslHours(batch.getRslHours())
                .thermalExposureEb(batch.getThermalExposureEb())
                .claimedNgoId(batch.getClaimedNgo() != null ? batch.getClaimedNgo().getId() : null)
                .claimedNgoName(batch.getClaimedNgo() != null ? batch.getClaimedNgo().getOrganizationName() : null)
                .claimedAt(batch.getClaimedAt())
                .deliveredAt(batch.getDeliveredAt())
                .deliveredMassKg(batch.getDeliveredMassKg())
                .biowasteDestination(batch.getBiowasteDestination())
                .createdAt(batch.getCreatedAt())
                .matches(matches == null ? List.of() : matches.stream().map(this::toMatchCandidate).toList())
                .build();
    }

    public BatchDtos.MatchCandidateDto toMatchCandidate(BatchMatch match) {
        return BatchDtos.MatchCandidateDto.builder()
                .matchId(match.getId())
                .ngoId(match.getNgo().getId())
                .ngoName(match.getNgo().getOrganizationName())
                .utilityScore(match.getUtilityScore())
                .distanceKm(match.getDistanceKm())
                .notifiedTier(match.getNotifiedTier())
                .status(match.getStatus())
                .build();
    }

    public BatchDtos.TaxReceiptDto toTaxReceiptDto(TaxReceipt receipt) {
        return BatchDtos.TaxReceiptDto.builder()
                .id(receipt.getId())
                .receiptNumber(receipt.getReceiptNumber())
                .batchId(receipt.getBatch().getId())
                .batchCode(receipt.getBatch().getBatchCode())
                .batchTitle(receipt.getBatch().getTitle())
                .donorName(receipt.getDonor().getOrganizationName())
                .deliveredMassKg(receipt.getDeliveredMassKg())
                .estimatedValueUsd(receipt.getEstimatedValueUsd())
                .co2eAvoidedKg(receipt.getCo2eAvoidedKg())
                .issuedAt(receipt.getIssuedAt())
                .build();
    }

    public RouteDtos.DeliveryRouteDto toDeliveryRouteDto(DeliveryRoute route) {
        return RouteDtos.DeliveryRouteDto.builder()
                .id(route.getId())
                .routeCode(route.getRouteCode())
                .courierId(route.getCourier().getId())
                .courierName(route.getCourier().getUser().getFullName())
                .vehicleCode(route.getCourier().getVehicleCode())
                .coolerTempC(route.getCourier().getCoolerTempC())
                .status(route.getStatus())
                .totalDistanceKm(route.getTotalDistanceKm())
                .estimatedDurationMin(route.getEstimatedDurationMin())
                .solverAlgorithm(route.getSolverAlgorithm())
                .createdAt(route.getCreatedAt())
                .completedAt(route.getCompletedAt())
                .stops(route.getStops().stream().map(this::toRouteStopDto).toList())
                .build();
    }

    public RouteDtos.RouteStopDto toRouteStopDto(RouteStop stop) {
        return RouteDtos.RouteStopDto.builder()
                .id(stop.getId())
                .batchId(stop.getBatch().getId())
                .batchCode(stop.getBatch().getBatchCode())
                .batchTitle(stop.getBatch().getTitle())
                .qrToken(stop.getBatch().getQrToken())
                .massKg(stop.getBatch().getMassKg())
                .stopOrder(stop.getStopOrder())
                .stopType(stop.getStopType())
                .locationName(stop.getLocationName())
                .latitude(stop.getLatitude())
                .longitude(stop.getLongitude())
                .timeWindowStart(stop.getTimeWindowStart())
                .timeWindowEnd(stop.getTimeWindowEnd())
                .estimatedArrival(stop.getEstimatedArrival())
                .actualArrival(stop.getActualArrival())
                .qrVerified(stop.getQrVerified())
                .custodyStatus(stop.getCustodyStatus())
                .build();
    }

    public TelemetryDtos.IotStationDto toIotStationDto(IotStation station) {
        return TelemetryDtos.IotStationDto.builder()
                .id(station.getId())
                .stationCode(station.getStationCode())
                .donorName(station.getDonor().getOrganizationName())
                .hardwareModel(station.getHardwareModel())
                .protocol(station.getProtocol())
                .calibrationStatus(station.getCalibrationStatus())
                .baselineNh3Ppm(station.getBaselineNh3Ppm())
                .baselineCh4Ppm(station.getBaselineCh4Ppm())
                .lastCalibratedAt(station.getLastCalibratedAt())
                .lastHeartbeatAt(station.getLastHeartbeatAt())
                .build();
    }

    public TelemetryDtos.TelemetryResponse toTelemetryResponse(TelemetryReading r, TelemetryDtos.RslResult rsl) {
        return TelemetryDtos.TelemetryResponse.builder()
                .id(r.getId())
                .stationCode(r.getStation() != null ? r.getStation().getStationCode() : null)
                .batchCode(r.getBatch() != null ? r.getBatch().getBatchCode() : null)
                .sourceType(r.getSourceType())
                .temperatureC(r.getTemperatureC())
                .humidityPct(r.getHumidityPct())
                .nh3Ppm(r.getNh3Ppm())
                .ch4Ppm(r.getCh4Ppm())
                .co2Ppm(r.getCo2Ppm())
                .weightKg(r.getWeightKg())
                .protocol(r.getProtocol())
                .thermalBreach(r.getThermalBreach())
                .recordedAt(r.getRecordedAt())
                .rslEvaluation(rsl)
                .build();
    }

    public KpiDtos.AuditLogDto toAuditLogDto(AuditLog log) {
        return KpiDtos.AuditLogDto.builder()
                .id(log.getId())
                .actorUserId(log.getActorUserId())
                .actorRole(log.getActorRole())
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .details(log.getDetails())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
