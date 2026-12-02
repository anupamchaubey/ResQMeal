package com.resqmeal.service;

import com.resqmeal.dto.KpiDtos;
import com.resqmeal.entity.DeliveryFeedback;
import com.resqmeal.entity.DeliveryRoute;
import com.resqmeal.entity.SurplusBatch;
import com.resqmeal.enums.BatchStatus;
import com.resqmeal.enums.FoodCategory;
import com.resqmeal.repository.DeliveryFeedbackRepository;
import com.resqmeal.repository.DeliveryRouteRepository;
import com.resqmeal.repository.SurplusBatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
public class KpiService {

    private final SurplusBatchRepository surplusBatchRepository;
    private final DeliveryRouteRepository deliveryRouteRepository;
    private final DeliveryFeedbackRepository deliveryFeedbackRepository;

    @Transactional(readOnly = true)
    public KpiDtos.KpiSummaryDto getCityKpis() {
        List<SurplusBatch> allBatches = surplusBatchRepository.findAll();
        List<DeliveryRoute> allRoutes = deliveryRouteRepository.findAll();
        List<DeliveryFeedback> allFeedback = deliveryFeedbackRepository.findAll();

        double totalLoggedMass = allBatches.stream().mapToDouble(SurplusBatch::getMassKg).sum();
        List<SurplusBatch> deliveredBatches = allBatches.stream()
                .filter(b -> b.getStatus() == BatchStatus.DELIVERED)
                .toList();

        double totalDeliveredMass = deliveredBatches.stream()
                .mapToDouble(b -> b.getDeliveredMassKg() != null ? b.getDeliveredMassKg() : b.getMassKg())
                .sum();

        double frrPct = totalLoggedMass > 0 ? (totalDeliveredMass / totalLoggedMass) * 100.0 : 0.0;

        double mttrMin = deliveredBatches.stream()
                .filter(b -> b.getDeliveredAt() != null && b.getCreatedAt() != null)
                .mapToDouble(b -> Math.max(1.0, Duration.between(b.getCreatedAt(), b.getDeliveredAt()).toMinutes()))
                .average()
                .orElse(0.0);

        long totalFeedback = allFeedback.size();
        long rejectedCount = allFeedback.stream().filter(f -> !Boolean.TRUE.equals(f.getAccepted())).count();
        double srrPct = totalFeedback > 0 ? ((double) rejectedCount / totalFeedback) * 100.0 : 0.0;

        double grossAvoidedGhgKg = deliveredBatches.stream()
                .mapToDouble(b -> {
                    double m = b.getDeliveredMassKg() != null ? b.getDeliveredMassKg() : b.getMassKg();
                    return m * b.getFoodCategory().getLandfillEmissionFactor();
                })
                .sum();

        double totalTransitDistKm = allRoutes.stream().mapToDouble(DeliveryRoute::getTotalDistanceKm).sum();
        double transitEmissionsKg = allRoutes.stream()
                .mapToDouble(r -> r.getTotalDistanceKm() * r.getCourier().getEmissionIntensityKgPerKm())
                .sum();

        double netAvoidedGhgKg = Math.max(0.0, grossAvoidedGhgKg - transitEmissionsKg);

        long divertedCount = allBatches.stream()
                .filter(b -> b.getStatus() == BatchStatus.DIVERTED_BIOWASTE)
                .count();

        return KpiDtos.KpiSummaryDto.builder()
                .foodRecoveryRatePct(round2(frrPct))
                .meanTimeToRescueMin(round2(mttrMin))
                .spoilageRejectionRatePct(round2(srrPct))
                .netAvoidedGhgKg(round2(netAvoidedGhgKg))
                .netAvoidedGhgTonnes(round2(netAvoidedGhgKg / 1000.0))
                .totalBatchesLogged((long) allBatches.size())
                .totalBatchesDelivered((long) deliveredBatches.size())
                .totalBatchesDivertedBiowaste(divertedCount)
                .totalLoggedMassKg(round2(totalLoggedMass))
                .totalDeliveredMassKg(round2(totalDeliveredMass))
                .totalTransitDistanceKm(round2(totalTransitDistKm))
                .build();
    }

    @Transactional(readOnly = true)
    public List<KpiDtos.CategoryForecastDto> getDemandForecast(Long donorIdOrNull) {
        List<SurplusBatch> batches = donorIdOrNull == null
                ? surplusBatchRepository.findAll()
                : surplusBatchRepository.findByDonorIdOrderByCreatedAtDesc(donorIdOrNull);

        Map<FoodCategory, List<SurplusBatch>> grouped = new EnumMap<>(FoodCategory.class);
        for (SurplusBatch b : batches) {
            grouped.computeIfAbsent(b.getFoodCategory(), k -> new ArrayList<>()).add(b);
        }

        List<KpiDtos.CategoryForecastDto> result = new ArrayList<>();
        for (Map.Entry<FoodCategory, List<SurplusBatch>> entry : grouped.entrySet()) {
            FoodCategory cat = entry.getKey();
            List<SurplusBatch> list = entry.getValue();
            double totalKg = list.stream().mapToDouble(SurplusBatch::getMassKg).sum();
            double avgKg = totalKg / list.size();
            String rec = avgKg > 25.0
                    ? "High recurring surplus: reduce prep batch size by 15% on peak days."
                    : "Moderate surplus: maintain current prep buffer and chill immediately at 4°C.";
            result.add(KpiDtos.CategoryForecastDto.builder()
                    .category(cat)
                    .batchCount((long) list.size())
                    .totalSurplusKg(round2(totalKg))
                    .avgBatchMassKg(round2(avgKg))
                    .prepRecommendation(rec)
                    .build());
        }
        return result;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
