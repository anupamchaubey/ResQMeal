package com.resqmeal.repository;

import com.resqmeal.entity.BatchMatch;
import com.resqmeal.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchMatchRepository extends JpaRepository<BatchMatch, Long> {
    List<BatchMatch> findByBatchIdOrderByUtilityScoreDesc(Long batchId);
    List<BatchMatch> findByNgoIdAndStatusOrderByUtilityScoreDesc(Long ngoId, MatchStatus status);
    Optional<BatchMatch> findByBatchIdAndNgoId(Long batchId, Long ngoId);
}
