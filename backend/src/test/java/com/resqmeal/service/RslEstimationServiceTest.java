package com.resqmeal.service;

import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.enums.FoodCategory;
import com.resqmeal.enums.FreshnessTier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class RslEstimationServiceTest {

    private RslEstimationService rslService;

    @BeforeEach
    void setUp() {
        rslService = new RslEstimationService();
        ReflectionTestUtils.setField(rslService, "minSafeHours", 2.0);
    }

    @Test
    void chilledFreshBatchPassesSafetyGate() {
        Instant now = Instant.now();
        TelemetryDtos.RslResult res = rslService.evaluate(
                FoodCategory.COOKED_MEALS, now.minus(1, ChronoUnit.HOURS), now,
                4.0, 55.0, 2.0, 3.0);

        assertEquals(FreshnessTier.FRESH, res.getFreshnessTier());
        assertTrue(res.getSafeForHumanConsumption());
        assertTrue(res.getRslHours() >= 2.0);
    }

    @Test
    void dangerZoneExposureFlagsUnsafeAndBlocksHumanConsumption() {
        Instant now = Instant.now();
        TelemetryDtos.RslResult res = rslService.evaluate(
                FoodCategory.COOKED_MEALS, now.minus(130, ChronoUnit.MINUTES), now,
                16.0, 65.0, 4.0, 4.0);

        assertEquals(FreshnessTier.UNSAFE, res.getFreshnessTier());
        assertFalse(res.getSafeForHumanConsumption());
    }

    @Test
    void highSpoilageGasFlagsSpoiled() {
        Instant now = Instant.now();
        TelemetryDtos.RslResult res = rslService.evaluate(
                FoodCategory.MEAT_POULTRY, now.minus(1, ChronoUnit.HOURS), now,
                4.0, 60.0, 28.0, 32.0);

        assertEquals(FreshnessTier.SPOILED, res.getFreshnessTier());
        assertFalse(res.getSafeForHumanConsumption());
    }
}
