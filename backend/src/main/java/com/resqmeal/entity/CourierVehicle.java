package com.resqmeal.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "courier_vehicles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CourierVehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "vehicle_code", nullable = false, unique = true, length = 40)
    private String vehicleCode;

    @Column(name = "vehicle_type", nullable = false, length = 60)
    private String vehicleType;

    /** Payload capacity Q_k in kg. */
    @Column(name = "payload_capacity_kg", nullable = false)
    @Builder.Default
    private Double payloadCapacityKg = 150.0;

    /** Vehicle emission intensity epsilon_k in kg CO2e/km. */
    @Column(name = "emission_intensity_kg_per_km", nullable = false)
    @Builder.Default
    private Double emissionIntensityKgPerKm = 0.21;

    @Column(name = "current_lat", nullable = false)
    private Double currentLat;

    @Column(name = "current_lon", nullable = false)
    private Double currentLon;

    @Column(name = "depot_lat", nullable = false)
    private Double depotLat;

    @Column(name = "depot_lon", nullable = false)
    private Double depotLon;

    @Column(name = "cooler_temp_c", nullable = false)
    @Builder.Default
    private Double coolerTempC = 3.5;

    @Column(nullable = false)
    @Builder.Default
    private Boolean available = true;
}
