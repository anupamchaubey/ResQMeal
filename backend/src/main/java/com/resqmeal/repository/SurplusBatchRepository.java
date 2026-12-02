package com.resqmeal.repository;

import com.resqmeal.entity.SurplusBatch;
import com.resqmeal.enums.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SurplusBatchRepository extends JpaRepository<SurplusBatch, Long> {
    Optional<SurplusBatch> findByBatchCode(String batchCode);
    Optional<SurplusBatch> findByQrToken(String qrToken);
    List<SurplusBatch> findByDonorIdOrderByCreatedAtDesc(Long donorId);
    List<SurplusBatch> findByClaimedNgoIdOrderByCreatedAtDesc(Long ngoId);
    List<SurplusBatch> findByStatusOrderByCreatedAtDesc(BatchStatus status);
    List<SurplusBatch> findByStatusAndCascadeNotifiedAtIsNullAndCreatedAtBefore(BatchStatus status, Instant cutoff);
}
