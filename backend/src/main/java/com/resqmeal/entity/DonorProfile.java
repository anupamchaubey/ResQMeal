package com.resqmeal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "donor_profiles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DonorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "organization_name", nullable = false, length = 160)
    private String organizationName;

    @Column(name = "business_type", nullable = false, length = 80)
    private String businessType;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "waiver_accepted", nullable = false)
    @Builder.Default
    private Boolean waiverAccepted = false;

    @Column(name = "waiver_accepted_at")
    private Instant waiverAcceptedAt;
}
