package com.resqmeal.dto;

import com.resqmeal.enums.FoodCategory;
import lombok.*;

import java.time.Instant;
import java.util.List;

public class KpiDtos {

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class KpiSummaryDto {
        /** Food Recovery Rate (%) — Pilot Target >= 85% */
        private Double foodRecoveryRatePct;
        /** Mean Time-to-Rescue (minutes) — Pilot Target <= 45 min */
        private Double meanTimeToRescueMin;
        /** Spoilage Rejection Rate (%) — Pilot Target < 2% */
        private Double spoilageRejectionRatePct;
        /** Net Avoided GHG Emissions (kg CO2e) */
        private Double netAvoidedGhgKg;
        /** Net Avoided GHG Emissions (tonnes CO2e) — Pilot Target > 1.8 t/mo */
        private Double netAvoidedGhgTonnes;

        private Long totalBatchesLogged;
        private Long totalBatchesDelivered;
        private Long totalBatchesDivertedBiowaste;
        private Double totalLoggedMassKg;
        private Double totalDeliveredMassKg;
        private Double totalTransitDistanceKm;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CategoryForecastDto {
        private FoodCategory category;
        private Long batchCount;
        private Double totalSurplusKg;
        private Double avgBatchMassKg;
        private String prepRecommendation;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AuditLogDto {
        private Long id;
        private Long actorUserId;
        private String actorRole;
        private String action;
        private String entityType;
        private Long entityId;
        private String details;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AdminOverviewDto {
        private KpiSummaryDto kpis;
        private List<AuthDtos.UserSummaryDto> pendingUsers;
        private List<TelemetryDtos.IotStationDto> iotStations;
        private List<AuditLogDto> recentAuditLogs;
    }
}
