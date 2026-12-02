package com.resqmeal.dto;

import com.resqmeal.enums.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;

public class TelemetryDtos {

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TelemetryIngestRequest {
        private String stationCode;
        private String batchCode;

        @NotNull @DecimalMin("-40.0") @DecimalMax("125.0")
        private Double temperatureC;

        @NotNull @DecimalMin("0.0") @DecimalMax("100.0")
        private Double humidityPct;

        @NotNull @Min(0)
        private Double nh3Ppm;

        @NotNull @Min(0)
        private Double ch4Ppm;

        private Double co2Ppm;
        private Double weightKg;
        private WirelessProtocol protocol;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CoolerTelemetryRequest {
        @NotNull
        private Long routeId;
        @NotNull @DecimalMin("-40.0") @DecimalMax("60.0")
        private Double temperatureC;
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0")
        private Double humidityPct;
        private Double currentLat;
        private Double currentLon;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RslResult {
        private FreshnessTier freshnessTier;
        private Double rslHours;
        private Double thermalExposureEb;
        private Boolean safeForHumanConsumption;
        private String gateReason;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TelemetryResponse {
        private Long id;
        private String stationCode;
        private String batchCode;
        private TelemetrySourceType sourceType;
        private Double temperatureC;
        private Double humidityPct;
        private Double nh3Ppm;
        private Double ch4Ppm;
        private Double co2Ppm;
        private Double weightKg;
        private WirelessProtocol protocol;
        private Boolean thermalBreach;
        private Instant recordedAt;
        private RslResult rslEvaluation;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class IotStationDto {
        private Long id;
        private String stationCode;
        private String donorName;
        private String hardwareModel;
        private WirelessProtocol protocol;
        private CalibrationStatus calibrationStatus;
        private Double baselineNh3Ppm;
        private Double baselineCh4Ppm;
        private Instant lastCalibratedAt;
        private Instant lastHeartbeatAt;
    }
}
