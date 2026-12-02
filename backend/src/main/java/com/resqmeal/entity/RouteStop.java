package com.resqmeal.entity;

import com.resqmeal.enums.CustodyStatus;
import com.resqmeal.enums.StopType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "route_stops")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RouteStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private DeliveryRoute route;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private SurplusBatch batch;

    @Column(name = "stop_order", nullable = false)
    private Integer stopOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "stop_type", nullable = false, length = 15)
    private StopType stopType;

    @Column(name = "location_name", nullable = false, length = 160)
    private String locationName;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "time_window_start", nullable = false)
    private Instant timeWindowStart;

    @Column(name = "time_window_end", nullable = false)
    private Instant timeWindowEnd;

    @Column(name = "estimated_arrival", nullable = false)
    private Instant estimatedArrival;

    @Column(name = "actual_arrival")
    private Instant actualArrival;

    @Column(name = "qr_verified", nullable = false)
    @Builder.Default
    private Boolean qrVerified = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "custody_status", nullable = false, length = 20)
    @Builder.Default
    private CustodyStatus custodyStatus = CustodyStatus.PENDING;
}
