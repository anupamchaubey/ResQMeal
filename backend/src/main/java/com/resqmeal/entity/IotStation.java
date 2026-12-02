package com.resqmeal.entity;

import com.resqmeal.enums.CalibrationStatus;
import com.resqmeal.enums.WirelessProtocol;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "iot_stations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IotStation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "station_code", nullable = false, unique = true, length = 50)
    private String stationCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private DonorProfile donor;

    @Column(name = "hardware_model", nullable = false, length = 100)
    @Builder.Default
    private String hardwareModel = "ESP32 + HX711 + DS18B20 + MQ135/MQ4";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private WirelessProtocol protocol = WirelessProtocol.WIFI;

    @Enumerated(EnumType.STRING)
    @Column(name = "calibration_status", nullable = false, length = 25)
    @Builder.Default
    private CalibrationStatus calibrationStatus = CalibrationStatus.HEALTHY;

    @Column(name = "baseline_nh3_ppm", nullable = false)
    @Builder.Default
    private Double baselineNh3Ppm = 2.0;

    @Column(name = "baseline_ch4_ppm", nullable = false)
    @Builder.Default
    private Double baselineCh4Ppm = 3.0;

    @Column(name = "last_calibrated_at")
    private Instant lastCalibratedAt;

    @Column(name = "last_heartbeat_at")
    private Instant lastHeartbeatAt;
}
