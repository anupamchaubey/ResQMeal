package com.resqmeal.controller;

import com.resqmeal.dto.AuthDtos;
import com.resqmeal.dto.KpiDtos;
import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.enums.VerificationStatus;
import com.resqmeal.security.UserPrincipal;
import com.resqmeal.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Administration", description = "Credentialing, IoT hardware health, and regulatory audit logs")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/overview")
    @Operation(summary = "Get city-wide KPIs, user roster, IoT station health, and audit logs")
    public ResponseEntity<KpiDtos.AdminOverviewDto> getOverview() {
        return ResponseEntity.ok(adminService.getAdminOverview());
    }

    @PatchMapping("/users/{userId}/status")
    @Operation(summary = "Update user verification status (VERIFIED, PENDING, SUSPENDED)")
    public ResponseEntity<AuthDtos.UserSummaryDto> updateUserStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId,
            @RequestParam VerificationStatus status) {
        return ResponseEntity.ok(adminService.updateVerificationStatus(principal.getId(), userId, status));
    }

    @PostMapping("/stations/{stationId}/recalibrate")
    @Operation(summary = "Trigger clean-air baseline recalibration for an IoT station")
    public ResponseEntity<TelemetryDtos.IotStationDto> recalibrateStation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long stationId) {
        return ResponseEntity.ok(adminService.recalibrateStation(principal.getId(), stationId));
    }
}
