package com.resqmeal.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ngo_profiles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class NgoProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "organization_name", nullable = false, length = 160)
    private String organizationName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "operating_start_hour", nullable = false)
    @Builder.Default
    private Integer operatingStartHour = 6;

    @Column(name = "operating_end_hour", nullable = false)
    @Builder.Default
    private Integer operatingEndHour = 23;

    @Column(name = "cold_storage_capacity_kg", nullable = false)
    @Builder.Default
    private Double coldStorageCapacityKg = 200.0;

    @Column(name = "available_capacity_kg", nullable = false)
    @Builder.Default
    private Double availableCapacityKg = 150.0;

    /** Local meal-demand urgency U_j in [0, 1]. */
    @Column(name = "urgency_score", nullable = false)
    @Builder.Default
    private Double urgencyScore = 0.7;

    /** Comma-separated dietary tags accepted (empty = all). */
    @Column(name = "dietary_restrictions", length = 255)
    private String dietaryRestrictions;

    /** Comma-separated allergens that this NGO cannot accept. */
    @Column(name = "excluded_allergens", length = 255)
    private String excludedAllergens;

    /** Historical acceptance reliability A_ij aggregate in [0, 1]. */
    @Column(name = "reliability_score", nullable = false)
    @Builder.Default
    private Double reliabilityScore = 0.9;
}
