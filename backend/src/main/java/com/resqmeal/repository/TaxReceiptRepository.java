package com.resqmeal.repository;

import com.resqmeal.entity.TaxReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaxReceiptRepository extends JpaRepository<TaxReceipt, Long> {
    List<TaxReceipt> findByDonorIdOrderByIssuedAtDesc(Long donorId);
    Optional<TaxReceipt> findByBatchId(Long batchId);
}
