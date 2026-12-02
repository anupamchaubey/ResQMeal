package com.resqmeal.controller;

import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.security.UserPrincipal;
import com.resqmeal.service.TelemetryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/telemetry")
@RequiredArgsConstructor
@Tag(name = "IoT Telemetry", description = "Layer 1 & 2 station and cold-chain transit telemetry ingestion")
public class TelemetryController {

    private final TelemetryService telemetryService;

    @PostMapping("/ingest")
    @PreAuthorize("hasAnyRole('DONOR', 'ADMIN')")
    @Operation(summary = "Ingest smart station sensor payload (weight, temp, RH, NH3, CH4) and evaluate RSL")
    public ResponseEntity<TelemetryDtos.TelemetryResponse> ingestStation(
            @Valid @RequestBody TelemetryDtos.TelemetryIngestRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(telemetryService.ingestStationTelemetry(req));
    }

    @PostMapping("/cooler")
    @PreAuthorize("hasRole('COURIER')")
    @Operation(summary = "Ingest 4G/5G insulated cooler temperature & GPS telemetry during transit")
    public ResponseEntity<TelemetryDtos.TelemetryResponse> ingestCooler(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TelemetryDtos.CoolerTelemetryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(telemetryService.ingestCoolerTelemetry(principal.getId(), req));
    }

    @GetMapping("/recent")
    @PreAuthorize("hasAnyRole('DONOR', 'NGO', 'COURIER', 'ADMIN')")
    @Operation(summary = "Fetch latest 50 telemetry readings")
    public ResponseEntity<List<TelemetryDtos.TelemetryResponse>> getRecent() {
        return ResponseEntity.ok(telemetryService.getRecentTelemetry());
    }
}
