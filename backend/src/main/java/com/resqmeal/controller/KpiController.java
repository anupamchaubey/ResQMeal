package com.resqmeal.controller;

import com.resqmeal.dto.KpiDtos;
import com.resqmeal.entity.DonorProfile;
import com.resqmeal.repository.DonorProfileRepository;
import com.resqmeal.security.UserPrincipal;
import com.resqmeal.service.KpiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/kpi")
@RequiredArgsConstructor
@Tag(name = "KPIs & Forecasting", description = "FRR, MTTR, SRR, Net Avoided GHG, and kitchen demand forecasting")
public class KpiController {

    private final KpiService kpiService;
    private final DonorProfileRepository donorProfileRepository;

    @GetMapping("/public")
    @Operation(summary = "Public anonymized ESG & KPI metrics (no donor identities exposed)")
    public ResponseEntity<KpiDtos.KpiSummaryDto> getPublicKpis() {
        return ResponseEntity.ok(kpiService.getCityKpis());
    }

    @GetMapping("/forecast/donor")
    @PreAuthorize("hasRole('DONOR')")
    @Operation(summary = "Kitchen overproduction & demand-forecasting analytics for authenticated donor")
    public ResponseEntity<List<KpiDtos.CategoryForecastDto>> getDonorForecast(
            @AuthenticationPrincipal UserPrincipal principal) {
        Long donorId = donorProfileRepository.findByUserId(principal.getId())
                .map(DonorProfile::getId)
                .orElse(null);
        return ResponseEntity.ok(kpiService.getDemandForecast(donorId));
    }

    @GetMapping("/forecast/city")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "City-wide surplus category analytics")
    public ResponseEntity<List<KpiDtos.CategoryForecastDto>> getCityForecast() {
        return ResponseEntity.ok(kpiService.getDemandForecast(null));
    }
}
