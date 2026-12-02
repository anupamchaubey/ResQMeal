package com.resqmeal.entity;

import com.resqmeal.enums.BatchStatus;
import com.resqmeal.enums.FoodCategory;
import com.resqmeal.enums.FreshnessTier;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "surplus_batches", indexes = {
        @Index(name = "idx_batch_status", columnList = "status"),
        @Index(name = "idx_batch_created", columnList = "created_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SurplusBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_code", nullable = false, unique = true, length = 40)
    private String batchCode;

    @Column(name = "qr_token", nullable = false, unique = true, length = 80)
    private String qrToken;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private DonorProfile donor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id")
    private IotStation station;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "food_category", nullable = false, length = 30)
    private FoodCategory foodCategory;

    @Column(name = "mass_kg", nullable = false)
    private Double massKg;

    @Column(length = 255)
    private String allergens;

    @Column(name = "dietary_tags", length = 255)
    private String dietaryTags;

    @Column(name = "prep_timestamp", nullable = false)
    private Instant prepTimestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private BatchStatus status = BatchStatus.LOGGED;

    @Enumerated(EnumType.STRING)
    @Column(name = "freshness_tier", nullable = false, length = 25)
    @Builder.Default
    private FreshnessTier freshnessTier = FreshnessTier.FRESH;

    /** Predicted Remaining Shelf Life L_hat_b(t) in hours. */
    @Column(name = "rsl_hours", nullable = false)
    private Double rslHours;

    /** Arrhenius cumulative thermal exposure E_b(t). */
    @Column(name = "thermal_exposure_eb", nullable = false)
    private Double thermalExposureEb;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claimed_ngo_id")
    private NgoProfile claimedNgo;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "cascade_notified_at")
    private Instant cascadeNotifiedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "delivered_mass_kg")
    private Double deliveredMassKg;

    @Column(name = "biowaste_destination", length = 120)
    private String biowasteDestination;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
