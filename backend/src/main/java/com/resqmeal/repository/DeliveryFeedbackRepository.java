package com.resqmeal.repository;

import com.resqmeal.entity.DeliveryFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeliveryFeedbackRepository extends JpaRepository<DeliveryFeedback, Long> {
    Optional<DeliveryFeedback> findByBatchId(Long batchId);
}
