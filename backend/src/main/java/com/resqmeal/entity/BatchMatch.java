package com.resqmeal.entity;

import com.resqmeal.enums.MatchStatus;
import com.resqmeal.enums.NotificationTier;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "batch_matches", uniqueConstraints = {
        @UniqueConstraint(name = "uk_batch_ngo_match", columnNames = {"batch_id", "ngo_id"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BatchMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private SurplusBatch batch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ngo_id", nullable = false)
    private NgoProfile ngo;

    @Column(name = "utility_score", nullable = false)
    private Double utilityScore;

    @Column(name = "distance_km", nullable = false)
    private Double distanceKm;

    @Enumerated(EnumType.STRING)
    @Column(name = "notified_tier", nullable = false, length = 20)
    @Builder.Default
    private NotificationTier notifiedTier = NotificationTier.PRIMARY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MatchStatus status = MatchStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
