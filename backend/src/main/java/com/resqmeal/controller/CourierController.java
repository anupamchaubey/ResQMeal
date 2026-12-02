package com.resqmeal.controller;

import com.resqmeal.dto.RouteDtos;
import com.resqmeal.entity.CourierVehicle;
import com.resqmeal.exception.ResourceNotFoundException;
import com.resqmeal.mapper.EntityMapper;
import com.resqmeal.repository.CourierVehicleRepository;
import com.resqmeal.repository.DeliveryRouteRepository;
import com.resqmeal.security.UserPrincipal;
import com.resqmeal.service.SurplusBatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/courier")
@RequiredArgsConstructor
@Tag(name = "Courier & VRPTW Routes", description = "Stage 4 & 5 dynamic VRPTW routes and QR custody handoffs")
public class CourierController {

    private final CourierVehicleRepository courierVehicleRepository;
    private final DeliveryRouteRepository deliveryRouteRepository;
    private final SurplusBatchService surplusBatchService;
    private final EntityMapper mapper;

    @GetMapping("/routes/my")
    @PreAuthorize("hasRole('COURIER')")
    @Transactional(readOnly = true)
    @Operation(summary = "List VRPTW delivery routes assigned to the authenticated courier")
    public ResponseEntity<List<RouteDtos.DeliveryRouteDto>> getMyRoutes(
            @AuthenticationPrincipal UserPrincipal principal) {
        CourierVehicle vehicle = courierVehicleRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Courier vehicle profile not found"));
        return ResponseEntity.ok(deliveryRouteRepository.findByCourierIdOrderByCreatedAtDesc(vehicle.getId())
                .stream()
                .map(mapper::toDeliveryRouteDto)
                .toList());
    }

    @GetMapping("/routes/all")
    @PreAuthorize("hasAnyRole('NGO', 'ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "View active and planned delivery routes for live tracking")
    public ResponseEntity<List<RouteDtos.DeliveryRouteDto>> getAllRoutes() {
        return ResponseEntity.ok(deliveryRouteRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(mapper::toDeliveryRouteDto)
                .toList());
    }

    @PostMapping("/stops/{stopId}/verify-qr")
    @PreAuthorize("hasRole('COURIER')")
    @Operation(summary = "Scan QR token to verify chain-of-custody at pickup or drop-off")
    public ResponseEntity<RouteDtos.DeliveryRouteDto> verifyQrCustody(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long stopId,
            @Valid @RequestBody RouteDtos.QrCustodyScanRequest req) {
        return ResponseEntity.ok(surplusBatchService.verifyQrCustody(principal.getId(), stopId, req));
    }
}
