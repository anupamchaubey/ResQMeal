package com.resqmeal.dto;

import com.resqmeal.enums.CustodyStatus;
import com.resqmeal.enums.RouteStatus;
import com.resqmeal.enums.StopType;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.Instant;
import java.util.List;

public class RouteDtos {

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DeliveryRouteDto {
        private Long id;
        private String routeCode;
        private Long courierId;
        private String courierName;
        private String vehicleCode;
        private Double coolerTempC;
        private RouteStatus status;
        private Double totalDistanceKm;
        private Double estimatedDurationMin;
        private String solverAlgorithm;
        private Instant createdAt;
        private Instant completedAt;
        private List<RouteStopDto> stops;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RouteStopDto {
        private Long id;
        private Long batchId;
        private String batchCode;
        private String batchTitle;
        private String qrToken;
        private Double massKg;
        private Integer stopOrder;
        private StopType stopType;
        private String locationName;
        private Double latitude;
        private Double longitude;
        private Instant timeWindowStart;
        private Instant timeWindowEnd;
        private Instant estimatedArrival;
        private Instant actualArrival;
        private Boolean qrVerified;
        private CustodyStatus custodyStatus;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor
    public static class QrCustodyScanRequest {
        @NotBlank
        private String qrToken;
        private Double deliveredMassKg;
    }
}
