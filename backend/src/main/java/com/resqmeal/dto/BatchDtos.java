package com.resqmeal.dto;

import com.resqmeal.enums.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;
import java.util.List;

public class BatchDtos {

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateBatchRequest {
        @NotBlank @Size(max = 160)
        private String title;

        @NotNull
        private FoodCategory foodCategory;

        @NotNull @Positive
        private Double massKg;

        private String allergens;
        private String dietaryTags;

        @NotNull
        private Instant prepTimestamp;

        private String stationCode;

        // Optional inline telemetry at logging time
        @DecimalMin("-40.0") @DecimalMax("125.0")
        private Double temperatureC;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private Double humidityPct;

        @Min(0)
        private Double nh3Ppm;

        @Min(0)
        private Double ch4Ppm;

        @Min(0)
        private Double co2Ppm;

        private WirelessProtocol protocol;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class BatchResponse {
        private Long id;
        private String batchCode;
        private String qrToken;
        private Long donorId;
        private String donorName;
        private String donorAddress;
        private String title;
        private FoodCategory foodCategory;
        private Double massKg;
        private String allergens;
        private String dietaryTags;
        private Instant prepTimestamp;
        private BatchStatus status;
        private FreshnessTier freshnessTier;
        private Double rslHours;
        private Double thermalExposureEb;
        private Long claimedNgoId;
        private String claimedNgoName;
        private Instant claimedAt;
        private Instant deliveredAt;
        private Double deliveredMassKg;
        private String biowasteDestination;
        private Instant createdAt;
        private List<MatchCandidateDto> matches;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MatchCandidateDto {
        private Long matchId;
        private Long ngoId;
        private String ngoName;
        private Double utilityScore;
        private Double distanceKm;
        private NotificationTier notifiedTier;
        private MatchStatus status;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DeliveryFeedbackRequest {
        @NotNull @Min(1) @Max(5)
        private Integer qualityRating;
        @NotNull
        private Boolean accepted;
        private String rejectionReason;
        private String notes;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TaxReceiptDto {
        private Long id;
        private String receiptNumber;
        private Long batchId;
        private String batchCode;
        private String batchTitle;
        private String donorName;
        private Double deliveredMassKg;
        private Double estimatedValueUsd;
        private Double co2eAvoidedKg;
        private Instant issuedAt;
    }
}
