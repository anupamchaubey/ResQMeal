package com.resqmeal.service;

import com.resqmeal.entity.*;
import com.resqmeal.enums.*;
import com.resqmeal.exception.BusinessRuleException;
import com.resqmeal.exception.ConflictException;
import com.resqmeal.exception.ResourceNotFoundException;
import com.resqmeal.repository.*;
import com.resqmeal.validation.BatchStateTransitionValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MatchingService {

    private final NgoProfileRepository ngoProfileRepository;
    private final BatchMatchRepository batchMatchRepository;
    private final SurplusBatchRepository surplusBatchRepository;
    private final BatchStateTransitionValidator stateValidator;
    private final AuditLogService auditLogService;

    @Value("${resqmeal.matching.max-distance-km:25.0}")
    private double maxDistanceKm;
    @Value("${resqmeal.matching.weight-distance:0.35}")
    private double w1;
    @Value("${resqmeal.matching.weight-capacity:0.25}")
    private double w2;
    @Value("${resqmeal.matching.weight-urgency:0.25}")
    private double w3;
    @Value("${resqmeal.matching.weight-reliability:0.15}")
    private double w4;
    @Value("${resqmeal.matching.cascade-timeout-minutes:5}")
    private long cascadeTimeoutMinutes;

    /**
     * Computes multi-criteria utility S_ij across verified, eligible NGOs and persists ranked BatchMatch records.
     */
    @Transactional
    public List<BatchMatch> matchBatchToNgos(SurplusBatch batch) {
        List<NgoProfile> verifiedNgos = ngoProfileRepository.findByUserVerificationStatus(VerificationStatus.VERIFIED);
        DonorProfile donor = batch.getDonor();

        List<BatchMatch> candidates = new ArrayList<>();
        for (NgoProfile ngo : verifiedNgos) {
            if (!isEligible(batch, ngo)) {
                continue;
            }
            double distKm = haversineKm(donor.getLatitude(), donor.getLongitude(),
                    ngo.getLatitude(), ngo.getLongitude());
            if (distKm > maxDistanceKm) {
                continue;
            }

            double distanceScore = 1.0 - (distKm / maxDistanceKm);
            double capacityRatio = ngo.getColdStorageCapacityKg() > 0
                    ? Math.min(1.0, ngo.getAvailableCapacityKg() / ngo.getColdStorageCapacityKg())
                    : 0.0;
            double urgency = Math.max(0.0, Math.min(1.0, ngo.getUrgencyScore()));
            double reliability = Math.max(0.0, Math.min(1.0, ngo.getReliabilityScore()));

            double utility = w1 * distanceScore + w2 * capacityRatio + w3 * urgency + w4 * reliability;
            utility = Math.round(utility * 10000.0) / 10000.0;

            candidates.add(BatchMatch.builder()
                    .batch(batch)
                    .ngo(ngo)
                    .utilityScore(utility)
                    .distanceKm(Math.round(distKm * 100.0) / 100.0)
                    .notifiedTier(NotificationTier.PRIMARY)
                    .status(MatchStatus.PENDING)
                    .build());
        }

        candidates.sort(Comparator.comparingDouble(BatchMatch::getUtilityScore).reversed());
        // Top 2 receive PRIMARY alert; remaining eligible NGOs are marked CASCADE
        for (int i = 0; i < candidates.size(); i++) {
            candidates.get(i).setNotifiedTier(i < 2 ? NotificationTier.PRIMARY : NotificationTier.CASCADE);
        }

        return batchMatchRepository.saveAll(candidates);
    }

    /**
     * Stage 3: Optimistic concurrency locking prevents double-booking when an NGO accepts a batch.
     */
    @Transactional
    public SurplusBatch claimBatch(Long batchId, Long ngoUserId) {
        NgoProfile ngo = ngoProfileRepository.findByUserId(ngoUserId)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found"));

        SurplusBatch batch = surplusBatchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Surplus batch not found"));

        if (batch.getStatus() != BatchStatus.AVAILABLE_FOR_CLAIM) {
            throw new ConflictException("Batch " + batch.getBatchCode() + " is no longer available (status: " + batch.getStatus() + ").");
        }
        if (ngo.getAvailableCapacityKg() < batch.getMassKg()) {
            throw new BusinessRuleException("Insufficient available cold-storage capacity at " + ngo.getOrganizationName());
        }

        stateValidator.validateTransition(batch.getStatus(), BatchStatus.CLAIMED);

        batch.setStatus(BatchStatus.CLAIMED);
        batch.setClaimedNgo(ngo);
        batch.setClaimedAt(Instant.now());

        ngo.setAvailableCapacityKg(Math.max(0.0, ngo.getAvailableCapacityKg() - batch.getMassKg()));
        ngoProfileRepository.save(ngo);

        List<BatchMatch> matches = batchMatchRepository.findByBatchIdOrderByUtilityScoreDesc(batchId);
        for (BatchMatch m : matches) {
            if (m.getNgo().getId().equals(ngo.getId())) {
                m.setStatus(MatchStatus.ACCEPTED);
            } else if (m.getStatus() == MatchStatus.PENDING) {
                m.setStatus(MatchStatus.EXPIRED);
            }
        }
        batchMatchRepository.saveAll(matches);

        SurplusBatch saved = surplusBatchRepository.saveAndFlush(batch);
        auditLogService.record(ngoUserId, UserRole.NGO.name(), "BATCH_CLAIMED", "SurplusBatch", saved.getId(),
                "NGO " + ngo.getOrganizationName() + " claimed batch " + saved.getBatchCode());
        return saved;
    }

    /**
     * Cascades unclaimed listings to secondary shelters after the 5-minute timeout.
     */
    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void cascadeUnclaimedBatches() {
        Instant cutoff = Instant.now().minus(cascadeTimeoutMinutes, ChronoUnit.MINUTES);
        List<SurplusBatch> stale = surplusBatchRepository
                .findByStatusAndCascadeNotifiedAtIsNullAndCreatedAtBefore(BatchStatus.AVAILABLE_FOR_CLAIM, cutoff);
        for (SurplusBatch batch : stale) {
            List<BatchMatch> matches = batchMatchRepository.findByBatchIdOrderByUtilityScoreDesc(batch.getId());
            for (BatchMatch m : matches) {
                if (m.getNotifiedTier() == NotificationTier.CASCADE && m.getStatus() == MatchStatus.PENDING) {
                    m.setNotifiedTier(NotificationTier.PRIMARY);
                }
            }
            batchMatchRepository.saveAll(matches);
            batch.setCascadeNotifiedAt(Instant.now());
            surplusBatchRepository.save(batch);
        }
    }

    private boolean isEligible(SurplusBatch batch, NgoProfile ngo) {
        if (ngo.getAvailableCapacityKg() < batch.getMassKg()) {
            return false;
        }
        if (ngo.getExcludedAllergens() != null && !ngo.getExcludedAllergens().isBlank()
                && batch.getAllergens() != null && !batch.getAllergens().isBlank()) {
            Set<String> excluded = parseCsvLower(ngo.getExcludedAllergens());
            Set<String> batchAllergens = parseCsvLower(batch.getAllergens());
            for (String a : batchAllergens) {
                if (excluded.contains(a)) {
                    return false;
                }
            }
        }
        return true;
    }

    private Set<String> parseCsvLower(String csv) {
        Set<String> set = new HashSet<>();
        for (String s : csv.split(",")) {
            String trimmed = s.trim().toLowerCase();
            if (!trimmed.isEmpty() && !"none".equals(trimmed)) {
                set.add(trimmed);
            }
        }
        return set;
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
