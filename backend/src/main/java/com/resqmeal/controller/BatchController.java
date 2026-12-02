package com.resqmeal.controller;

import com.resqmeal.dto.BatchDtos;
import com.resqmeal.security.UserPrincipal;
import com.resqmeal.service.SurplusBatchService;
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
@RequestMapping("/api/v1/batches")
@RequiredArgsConstructor
@Tag(name = "Surplus Batches", description = "Stages 1-5 surplus logging, RSL gating, NGO claiming, and feedback")
public class BatchController {

    private final SurplusBatchService surplusBatchService;

    @PostMapping
    @PreAuthorize("hasRole('DONOR')")
    @Operation(summary = "Stage 1 & 2: Log surplus batch with IoT telemetry and run RSL safety gate")
    public ResponseEntity<BatchDtos.BatchResponse> createBatch(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BatchDtos.CreateBatchRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(surplusBatchService.createBatch(principal.getId(), req));
    }

    @GetMapping("/donor/my")
    @PreAuthorize("hasRole('DONOR')")
    @Operation(summary = "List surplus batches logged by the authenticated donor")
    public ResponseEntity<List<BatchDtos.BatchResponse>> getDonorBatches(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(surplusBatchService.getDonorBatches(principal.getId()));
    }

    @GetMapping("/donor/receipts")
    @PreAuthorize("hasRole('DONOR')")
    @Operation(summary = "List charitable tax receipts issued to the authenticated donor")
    public ResponseEntity<List<BatchDtos.TaxReceiptDto>> getDonorTaxReceipts(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(surplusBatchService.getDonorTaxReceipts(principal.getId()));
    }

    @GetMapping("/ngo/available")
    @PreAuthorize("hasRole('NGO')")
    @Operation(summary = "Stage 3: List matched surplus batches available for claim by the NGO")
    public ResponseEntity<List<BatchDtos.BatchResponse>> getNgoAvailableBatches(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(surplusBatchService.getNgoAvailableBatches(principal.getId()));
    }

    @GetMapping("/ngo/claimed")
    @PreAuthorize("hasRole('NGO')")
    @Operation(summary = "List batches claimed or received by the authenticated NGO")
    public ResponseEntity<List<BatchDtos.BatchResponse>> getNgoClaimedBatches(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(surplusBatchService.getNgoClaimedBatches(principal.getId()));
    }

    @PostMapping("/{batchId}/claim")
    @PreAuthorize("hasRole('NGO')")
    @Operation(summary = "Stage 3 & 4: Claim a surplus batch (optimistic lock) and trigger ALNS VRPTW dispatch")
    public ResponseEntity<BatchDtos.BatchResponse> claimBatch(
            @PathVariable Long batchId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(surplusBatchService.claimAndDispatch(batchId, principal.getId()));
    }

    @PostMapping("/{batchId}/feedback")
    @PreAuthorize("hasRole('NGO')")
    @Operation(summary = "Stage 5: Submit quality rating and acceptance feedback upon delivery")
    public ResponseEntity<BatchDtos.BatchResponse> submitFeedback(
            @PathVariable Long batchId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BatchDtos.DeliveryFeedbackRequest req) {
        return ResponseEntity.ok(surplusBatchService.submitFeedback(batchId, principal.getId(), req));
    }
}
