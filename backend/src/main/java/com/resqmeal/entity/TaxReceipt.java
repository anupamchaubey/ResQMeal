package com.resqmeal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "tax_receipts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TaxReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "receipt_number", nullable = false, unique = true, length = 50)
    private String receiptNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false, unique = true)
    private SurplusBatch batch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private DonorProfile donor;

    @Column(name = "delivered_mass_kg", nullable = false)
    private Double deliveredMassKg;

    @Column(name = "estimated_value_usd", nullable = false)
    private Double estimatedValueUsd;

    @Column(name = "co2e_avoided_kg", nullable = false)
    private Double co2eAvoidedKg;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    @PrePersist
    protected void onCreate() {
        issuedAt = Instant.now();
    }
}
