package com.resqmeal.service;

import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.enums.FoodCategory;
import com.resqmeal.enums.FreshnessTier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Layer 3: Dynamic Remaining Shelf-Life (RSL) Estimation Engine.
 * Combines Arrhenius cumulative thermal exposure E_b(t) with environmental
 * and VOC gas sensor features (NH3, CH4, humidity, danger zone) to classify
 * freshness tier and output continuous RSL L_hat_b(t) in hours.
 */
@Service
public class RslEstimationService {

    private static final double GAS_CONSTANT_R = 8.314;
    private static final double REFERENCE_TEMP_K = 277.15; // 4°C cold-chain reference

    @Value("${resqmeal.rsl.min-safe-hours:2.0}")
    private double minSafeHours;

    public TelemetryDtos.RslResult evaluate(FoodCategory category, Instant prepTimestamp, Instant evalTime,
                                            double temperatureC, double humidityPct,
                                            double nh3Ppm, double ch4Ppm) {
        double elapsedHours = Math.max(0.0, Duration.between(prepTimestamp, evalTime).toMinutes() / 60.0);
        double tempK = temperatureC + 273.15;
        double ea = category.getActivationEnergyJPerMol();

        // Arrhenius rate ratio relative to 4°C cold-chain baseline
        double rateRatio = Math.exp((-ea / GAS_CONSTANT_R) * ((1.0 / tempK) - (1.0 / REFERENCE_TEMP_K)));
        double thermalExposureEb = elapsedHours * Math.exp(-ea / (GAS_CONSTANT_R * tempK)) * 1e9;

        // Effective thermal age in reference-equivalent hours
        double effectiveAgeHours = elapsedHours * rateRatio;

        // Gas/VOC spoilage penalty (MQ135 NH3 & MQ4 CH4)
        double gasPenaltyHours = Math.max(0.0, (nh3Ppm - 5.0) * 0.45) + Math.max(0.0, (ch4Ppm - 8.0) * 0.35);
        double humidityPenaltyHours = humidityPct > 85.0 ? (humidityPct - 85.0) * 0.08 : 0.0;

        double rawRsl = category.getBaselineShelfLifeHours() - effectiveAgeHours - gasPenaltyHours - humidityPenaltyHours;
        double rslHours = Math.max(0.0, Math.round(rawRsl * 100.0) / 100.0);

        boolean inBacterialDangerZone = temperatureC > 5.0 && temperatureC < 60.0 && elapsedHours > 2.0;

        FreshnessTier tier;
        String gateReason;
        if (nh3Ppm >= 25.0 || ch4Ppm >= 30.0 || rslHours <= 0.25) {
            tier = FreshnessTier.SPOILED;
            gateReason = "High VOC spoilage gas or zero remaining shelf life; divert to composting/anaerobic digestion.";
        } else if (inBacterialDangerZone || temperatureC > 15.0 && elapsedHours > 1.5 || nh3Ppm >= 15.0) {
            tier = FreshnessTier.UNSAFE;
            gateReason = "Thermal danger-zone exposure (5°C-60°C) or elevated NH3; unsafe for human consumption.";
        } else if (rslHours < minSafeHours || nh3Ppm >= 10.0) {
            tier = FreshnessTier.EARLY_SPOILAGE;
            gateReason = String.format("RSL (%.2f h) below minimum safe threshold (%.1f h); divert to bio-waste.", rslHours, minSafeHours);
        } else {
            tier = FreshnessTier.FRESH;
            gateReason = String.format("Verified FRESH (RSL %.2f h >= %.1f h); cleared for human redistribution.", rslHours, minSafeHours);
        }

        boolean safe = (tier == FreshnessTier.FRESH) && (rslHours >= minSafeHours);

        return TelemetryDtos.RslResult.builder()
                .freshnessTier(tier)
                .rslHours(rslHours)
                .thermalExposureEb(Math.round(thermalExposureEb * 10000.0) / 10000.0)
                .safeForHumanConsumption(safe)
                .gateReason(gateReason)
                .build();
    }
}
