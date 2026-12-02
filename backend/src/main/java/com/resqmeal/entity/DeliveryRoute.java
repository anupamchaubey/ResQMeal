package com.resqmeal.entity;

import com.resqmeal.enums.RouteStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "delivery_routes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DeliveryRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_code", nullable = false, unique = true, length = 40)
    private String routeCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "courier_id", nullable = false)
    private CourierVehicle courier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RouteStatus status = RouteStatus.PLANNED;

    @Column(name = "total_distance_km", nullable = false)
    @Builder.Default
    private Double totalDistanceKm = 0.0;

    @Column(name = "estimated_duration_min", nullable = false)
    @Builder.Default
    private Double estimatedDurationMin = 0.0;

    @Column(name = "solver_algorithm", nullable = false, length = 40)
    @Builder.Default
    private String solverAlgorithm = "ALNS_VRPTW";

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stopOrder ASC")
    @Builder.Default
    private List<RouteStop> stops = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
