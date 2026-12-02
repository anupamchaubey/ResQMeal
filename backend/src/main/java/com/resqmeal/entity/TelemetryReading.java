package com.resqmeal.entity;

import com.resqmeal.enums.TelemetrySourceType;
import com.resqmeal.enums.WirelessProtocol;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "telemetry_readings", indexes = {
        @Index(name = "idx_telemetry_recorded", columnList = "recorded_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TelemetryReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private SurplusBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id")
    private IotStation station;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id")
    private DeliveryRoute route;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 25)
    private TelemetrySourceType sourceType;

    @Column(name = "temperature_c", nullable = false)
    private Double temperatureC;

    @Column(name = "humidity_pct", nullable = false)
    private Double humidityPct;

    @Column(name = "nh3_ppm", nullable = false)
    @Builder.Default
    private Double nh3Ppm = 0.0;

    @Column(name = "ch4_ppm", nullable = false)
    @Builder.Default
    private Double ch4Ppm = 0.0;

    @Column(name = "co2_ppm", nullable = false)
    @Builder.Default
    private Double co2Ppm = 400.0;

    @Column(name = "weight_kg")
    private Double weightKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private WirelessProtocol protocol = WirelessProtocol.WIFI;

    @Column(name = "thermal_breach", nullable = false)
    @Builder.Default
    private Boolean thermalBreach = false;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @PrePersist
    protected void onCreate() {
        if (recordedAt == null) {
            recordedAt = Instant.now();
        }
    }
}
