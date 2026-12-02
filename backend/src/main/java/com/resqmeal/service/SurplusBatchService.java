package com.resqmeal.service;

import com.resqmeal.dto.BatchDtos;
import com.resqmeal.dto.RouteDtos;
import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.entity.*;
import com.resqmeal.enums.*;
import com.resqmeal.exception.BusinessRuleException;
import com.resqmeal.exception.ResourceNotFoundException;
import com.resqmeal.exception.UnauthorizedActionException;
import com.resqmeal.mapper.EntityMapper;
import com.resqmeal.repository.*;
import com.resqmeal.validation.BatchStateTransitionValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SurplusBatchService {

    private final SurplusBatchRepository surplusBatchRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final IotStationRepository iotStationRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;
    private final BatchMatchRepository batchMatchRepository;
    private final RouteStopRepository routeStopRepository;
    private final DeliveryRouteRepository deliveryRouteRepository;
    private final DeliveryFeedbackRepository deliveryFeedbackRepository;
    private final TaxReceiptRepository taxReceiptRepository;

    private final RslEstimationService rslEstimationService;
    private final MatchingService matchingService;
    private final VrptwSolverService vrptwSolverService;
    private final BatchStateTransitionValidator stateValidator;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    /**
     * Stage 1 & 2: Automated Surplus Capture + Safety/RSL Gate + Stage 3 NGO Matching.
     */
    @Transactional
    public BatchDtos.BatchResponse createBatch(Long donorUserId, BatchDtos.CreateBatchRequest req) {
        DonorProfile donor = donorProfileRepository.findByUserId(donorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));

        if (!Boolean.TRUE.equals(donor.getWaiverAccepted())) {
            throw new BusinessRuleException("Please accept the Good Samaritan digital liability waiver before logging surplus.");
        }

        IotStation station = null;
        if (req.getStationCode() != null && !req.getStationCode().isBlank()) {
            station = iotStationRepository.findByStationCode(req.getStationCode()).orElse(null);
        }

        double tempC = req.getTemperatureC() != null ? req.getTemperatureC() : 4.0;
        double humidityPct = req.getHumidityPct() != null ? req.getHumidityPct() : 55.0;
        double nh3Ppm = req.getNh3Ppm() != null ? req.getNh3Ppm() : 2.0;
        double ch4Ppm = req.getCh4Ppm() != null ? req.getCh4Ppm() : 3.0;
        double co2Ppm = req.getCo2Ppm() != null ? req.getCo2Ppm() : 420.0;

        Instant now = Instant.now();
        TelemetryDtos.RslResult rsl = rslEstimationService.evaluate(
                req.getFoodCategory(), req.getPrepTimestamp(), now, tempC, humidityPct, nh3Ppm, ch4Ppm);

        String batchCode = "BTH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String qrToken = "QR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        SurplusBatch batch = SurplusBatch.builder()
                .batchCode(batchCode)
                .qrToken(qrToken)
                .donor(donor)
                .station(station)
                .title(req.getTitle())
                .foodCategory(req.getFoodCategory())
                .massKg(req.getMassKg())
                .allergens(req.getAllergens())
                .dietaryTags(req.getDietaryTags())
                .prepTimestamp(req.getPrepTimestamp())
                .freshnessTier(rsl.getFreshnessTier())
                .rslHours(rsl.getRslHours())
                .thermalExposureEb(rsl.getThermalExposureEb())
                .status(rsl.getSafeForHumanConsumption()
                        ? BatchStatus.AVAILABLE_FOR_CLAIM
                        : BatchStatus.DIVERTED_BIOWASTE)
                .biowasteDestination(rsl.getSafeForHumanConsumption()
                        ? null
                        : "Municipal Composting & Anaerobic Digestion Hub")
                .build();

        batch = surplusBatchRepository.save(batch);

        TelemetryReading initialReading = TelemetryReading.builder()
                .batch(batch)
                .station(station)
                .sourceType(TelemetrySourceType.STATION)
                .temperatureC(tempC)
                .humidityPct(humidityPct)
                .nh3Ppm(nh3Ppm)
                .ch4Ppm(ch4Ppm)
                .co2Ppm(co2Ppm)
                .weightKg(req.getMassKg())
                .protocol(req.getProtocol() != null ? req.getProtocol() : WirelessProtocol.WIFI)
                .thermalBreach(!rsl.getSafeForHumanConsumption())
                .recordedAt(now)
                .build();
        telemetryReadingRepository.save(initialReading);

        List<BatchMatch> matches = List.of();
        if (batch.getStatus() == BatchStatus.AVAILABLE_FOR_CLAIM) {
            matches = matchingService.matchBatchToNgos(batch);
        }

        auditLogService.record(donorUserId, UserRole.DONOR.name(), "BATCH_LOGGED", "SurplusBatch", batch.getId(),
                String.format("Batch %s (%s, %.1f kg) -> %s (RSL=%.2f h)",
                        batch.getBatchCode(), batch.getFreshnessTier(), batch.getMassKg(),
                        batch.getStatus(), batch.getRslHours()));

        return mapper.toBatchResponse(batch, matches);
    }

    /**
     * Stage 3 + Stage 4: NGO accepts batch (optimistic lock) and VRPTW solver dispatches courier.
     */
    @Transactional
    public BatchDtos.BatchResponse claimAndDispatch(Long batchId, Long ngoUserId) {
        SurplusBatch claimed = matchingService.claimBatch(batchId, ngoUserId);
        vrptwSolverService.dispatchClaimedBatch(claimed);
        List<BatchMatch> matches = batchMatchRepository.findByBatchIdOrderByUtilityScoreDesc(batchId);
        return mapper.toBatchResponse(claimed, matches);
    }

    /**
     * Stage 4 & 5: Courier scans QR code for pickup or drop-off custody handoff.
     */
    @Transactional
    public RouteDtos.DeliveryRouteDto verifyQrCustody(Long courierUserId, Long stopId, RouteDtos.QrCustodyScanRequest req) {
        RouteStop stop = routeStopRepository.findById(stopId)
                .orElseThrow(() -> new ResourceNotFoundException("Route stop not found"));

        DeliveryRoute route = stop.getRoute();
        if (!route.getCourier().getUser().getId().equals(courierUserId)) {
            throw new UnauthorizedActionException("You are not assigned to this delivery route.");
        }

        SurplusBatch batch = stop.getBatch();
        if (!batch.getQrToken().equalsIgnoreCase(req.getQrToken().trim())) {
            throw new BusinessRuleException("QR custody token mismatch for batch " + batch.getBatchCode());
        }
        if (stop.getCustodyStatus() == CustodyStatus.COMPLETED) {
            throw new BusinessRuleException("Stop already verified and completed.");
        }

        Instant now = Instant.now();
        stop.setQrVerified(true);
        stop.setCustodyStatus(CustodyStatus.COMPLETED);
        stop.setActualArrival(now);
        routeStopRepository.save(stop);

        if (stop.getStopType() == StopType.PICKUP) {
            stateValidator.validateTransition(batch.getStatus(), BatchStatus.IN_TRANSIT);
            batch.setStatus(BatchStatus.IN_TRANSIT);
            if (route.getStatus() == RouteStatus.PLANNED) {
                route.setStatus(RouteStatus.ACTIVE);
            }
            auditLogService.record(courierUserId, UserRole.COURIER.name(), "QR_PICKUP_VERIFIED",
                    "SurplusBatch", batch.getId(), "Custody transferred at pickup for " + batch.getBatchCode());
        } else {
            stateValidator.validateTransition(batch.getStatus(), BatchStatus.DELIVERED);
            batch.setStatus(BatchStatus.DELIVERED);
            batch.setDeliveredAt(now);
            double deliveredMass = req.getDeliveredMassKg() != null ? req.getDeliveredMassKg() : batch.getMassKg();
            batch.setDeliveredMassKg(deliveredMass);

            // Auto-issue charitable tax receipt
            issueTaxReceipt(batch, deliveredMass);

            boolean allDone = route.getStops().stream().allMatch(s -> s.getCustodyStatus() == CustodyStatus.COMPLETED);
            if (allDone) {
                route.setStatus(RouteStatus.COMPLETED);
                route.setCompletedAt(now);
            }
            auditLogService.record(courierUserId, UserRole.COURIER.name(), "QR_DELIVERY_VERIFIED",
                    "SurplusBatch", batch.getId(), "Delivered " + batch.getBatchCode() + " (" + deliveredMass + " kg)");
        }

        surplusBatchRepository.save(batch);
        deliveryRouteRepository.save(route);
        return mapper.toDeliveryRouteDto(route);
    }

    /**
     * Stage 5: NGO submits quality rating upon receipt; updates donor/NGO reliability A_ij.
     */
    @Transactional
    public BatchDtos.BatchResponse submitFeedback(Long batchId, Long ngoUserId, BatchDtos.DeliveryFeedbackRequest req) {
        NgoProfile ngo = ngoProfileRepository.findByUserId(ngoUserId)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found"));
        SurplusBatch batch = surplusBatchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Surplus batch not found"));

        if (batch.getClaimedNgo() == null || !batch.getClaimedNgo().getId().equals(ngo.getId())) {
            throw new UnauthorizedActionException("Only the claiming NGO can rate this delivery.");
        }
        if (batch.getStatus() != BatchStatus.DELIVERED) {
            throw new BusinessRuleException("Feedback can only be submitted after delivery.");
        }
        if (deliveryFeedbackRepository.findByBatchId(batchId).isPresent()) {
            throw new BusinessRuleException("Feedback has already been submitted for this batch.");
        }

        DeliveryFeedback feedback = DeliveryFeedback.builder()
                .batch(batch)
                .ngo(ngo)
                .qualityRating(req.getQualityRating())
                .accepted(req.getAccepted())
                .rejectionReason(req.getRejectionReason())
                .notes(req.getNotes())
                .build();
        deliveryFeedbackRepository.save(feedback);

        if (!Boolean.TRUE.equals(req.getAccepted())) {
            stateValidator.validateTransition(batch.getStatus(), BatchStatus.DIVERTED_BIOWASTE);
        } else {
            // Update NGO reliability score A_ij smoothly
            double updatedRel = Math.min(1.0, ngo.getReliabilityScore() * 0.8 + (req.getQualityRating() / 5.0) * 0.2);
            ngo.setReliabilityScore(Math.round(updatedRel * 1000.0) / 1000.0);
            ngoProfileRepository.save(ngo);
        }

        auditLogService.record(ngoUserId, UserRole.NGO.name(), "DELIVERY_FEEDBACK", "SurplusBatch", batch.getId(),
                "Rating: " + req.getQualityRating() + "/5, Accepted: " + req.getAccepted());

        return mapper.toBatchResponse(batch, batchMatchRepository.findByBatchIdOrderByUtilityScoreDesc(batchId));
    }

    @Transactional(readOnly = true)
    public List<BatchDtos.BatchResponse> getDonorBatches(Long donorUserId) {
        DonorProfile donor = donorProfileRepository.findByUserId(donorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
        return surplusBatchRepository.findByDonorIdOrderByCreatedAtDesc(donor.getId())
                .stream()
                .map(b -> mapper.toBatchResponse(b, batchMatchRepository.findByBatchIdOrderByUtilityScoreDesc(b.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BatchDtos.TaxReceiptDto> getDonorTaxReceipts(Long donorUserId) {
        DonorProfile donor = donorProfileRepository.findByUserId(donorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
        return taxReceiptRepository.findByDonorIdOrderByIssuedAtDesc(donor.getId())
                .stream()
                .map(mapper::toTaxReceiptDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BatchDtos.BatchResponse> getNgoAvailableBatches(Long ngoUserId) {
        NgoProfile ngo = ngoProfileRepository.findByUserId(ngoUserId)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found"));
        return batchMatchRepository.findByNgoIdAndStatusOrderByUtilityScoreDesc(ngo.getId(), MatchStatus.PENDING)
                .stream()
                .filter(m -> m.getBatch().getStatus() == BatchStatus.AVAILABLE_FOR_CLAIM)
                .map(m -> mapper.toBatchResponse(m.getBatch(), List.of(m)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BatchDtos.BatchResponse> getNgoClaimedBatches(Long ngoUserId) {
        NgoProfile ngo = ngoProfileRepository.findByUserId(ngoUserId)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found"));
        return surplusBatchRepository.findByClaimedNgoIdOrderByCreatedAtDesc(ngo.getId())
                .stream()
                .map(b -> mapper.toBatchResponse(b, List.of()))
                .toList();
    }

    private void issueTaxReceipt(SurplusBatch batch, double deliveredMassKg) {
        if (taxReceiptRepository.findByBatchId(batch.getId()).isPresent()) {
            return;
        }
        double valueUsd = Math.round(deliveredMassKg * batch.getFoodCategory().getEstimatedValuePerKgUsd() * 100.0) / 100.0;
        double co2eKg = Math.round(deliveredMassKg * batch.getFoodCategory().getLandfillEmissionFactor() * 100.0) / 100.0;
        TaxReceipt receipt = TaxReceipt.builder()
                .receiptNumber("TAX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .batch(batch)
                .donor(batch.getDonor())
                .deliveredMassKg(deliveredMassKg)
                .estimatedValueUsd(valueUsd)
                .co2eAvoidedKg(co2eKg)
                .build();
        taxReceiptRepository.save(receipt);
    }
}
