package com.resqmeal.config;

import com.resqmeal.entity.*;
import com.resqmeal.enums.*;
import com.resqmeal.repository.*;
import com.resqmeal.service.MatchingService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@ConditionalOnProperty(name = "resqmeal.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final CourierVehicleRepository courierVehicleRepository;
    private final IotStationRepository iotStationRepository;
    private final SurplusBatchRepository surplusBatchRepository;
    private final DeliveryFeedbackRepository deliveryFeedbackRepository;
    private final TaxReceiptRepository taxReceiptRepository;
    private final DeliveryRouteRepository deliveryRouteRepository;
    private final MatchingService matchingService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        String defaultHash = passwordEncoder.encode("ResQMeal@2026");

        // 1. Admin
        userRepository.save(User.builder()
                .email("admin@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("Dr. Anjaneyulu Kunchala (City Admin)")
                .phone("+91-9810000001")
                .role(UserRole.ADMIN)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());

        // 2. Donors
        User donorUser1 = userRepository.save(User.builder()
                .email("donor@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("Grand Kitchen Catering")
                .phone("+91-9810000002")
                .role(UserRole.DONOR)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
        DonorProfile donor1 = donorProfileRepository.save(DonorProfile.builder()
                .user(donorUser1)
                .organizationName("Grand Kitchen Catering")
                .businessType("Hospitality & Banquet")
                .address("Knowledge Park II, Greater Noida")
                .latitude(28.4744)
                .longitude(77.5040)
                .waiverAccepted(true)
                .waiverAcceptedAt(Instant.now().minus(5, ChronoUnit.DAYS))
                .build());

        User donorUser2 = userRepository.save(User.builder()
                .email("bistro@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("FreshMart Supermarket")
                .phone("+91-9810000003")
                .role(UserRole.DONOR)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
        DonorProfile donor2 = donorProfileRepository.save(DonorProfile.builder()
                .user(donorUser2)
                .organizationName("FreshMart Supermarket")
                .businessType("Retail Grocery")
                .address("Alpha I Commercial Belt, Greater Noida")
                .latitude(28.4680)
                .longitude(77.5150)
                .waiverAccepted(true)
                .waiverAcceptedAt(Instant.now().minus(3, ChronoUnit.DAYS))
                .build());

        // 3. IoT Stations
        IotStation stn1 = iotStationRepository.save(IotStation.builder()
                .stationCode("STN-GK-01")
                .donor(donor1)
                .hardwareModel("ESP32 + HX711 + DS18B20 + MQ135/MQ4")
                .protocol(WirelessProtocol.WIFI)
                .calibrationStatus(CalibrationStatus.HEALTHY)
                .baselineNh3Ppm(2.0)
                .baselineCh4Ppm(3.0)
                .lastCalibratedAt(Instant.now().minus(2, ChronoUnit.DAYS))
                .lastHeartbeatAt(Instant.now())
                .build());

        iotStationRepository.save(IotStation.builder()
                .stationCode("STN-FM-02")
                .donor(donor2)
                .hardwareModel("ARM Cortex-M4 + SHT31 + MQ135")
                .protocol(WirelessProtocol.BLE_ZIGBEE)
                .calibrationStatus(CalibrationStatus.DRIFT_WARNING)
                .baselineNh3Ppm(2.2)
                .baselineCh4Ppm(3.1)
                .lastCalibratedAt(Instant.now().minus(14, ChronoUnit.DAYS))
                .lastHeartbeatAt(Instant.now().minus(15, ChronoUnit.MINUTES))
                .build());

        // 4. NGOs
        User ngoUser1 = userRepository.save(User.builder()
                .email("ngo@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("Hope Community Kitchen")
                .phone("+91-9810000004")
                .role(UserRole.NGO)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
        NgoProfile ngo1 = ngoProfileRepository.save(NgoProfile.builder()
                .user(ngoUser1)
                .organizationName("Hope Community Kitchen")
                .address("Sector Beta II, Greater Noida")
                .latitude(28.4810)
                .longitude(77.5210)
                .coldStorageCapacityKg(250.0)
                .availableCapacityKg(180.0)
                .urgencyScore(0.88)
                .reliabilityScore(0.94)
                .excludedAllergens("peanuts")
                .build());

        User ngoUser2 = userRepository.save(User.builder()
                .email("shelter2@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("Asha Night Shelter")
                .phone("+91-9810000005")
                .role(UserRole.NGO)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
        ngoProfileRepository.save(NgoProfile.builder()
                .user(ngoUser2)
                .organizationName("Asha Night Shelter")
                .address("Pari Chowk Relief Hub, Greater Noida")
                .latitude(28.4652)
                .longitude(77.5105)
                .coldStorageCapacityKg(180.0)
                .availableCapacityKg(140.0)
                .urgencyScore(0.75)
                .reliabilityScore(0.90)
                .build());

        // 5. Couriers
        User courierUser1 = userRepository.save(User.builder()
                .email("courier@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("Paramveer Singh (Courier)")
                .phone("+91-9810000006")
                .role(UserRole.COURIER)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
        CourierVehicle v1 = courierVehicleRepository.save(CourierVehicle.builder()
                .user(courierUser1)
                .vehicleCode("EV-VAN-01")
                .vehicleType("Refrigerated EV Van")
                .payloadCapacityKg(200.0)
                .emissionIntensityKgPerKm(0.05)
                .currentLat(28.4720)
                .currentLon(77.5080)
                .depotLat(28.4700)
                .depotLon(77.5050)
                .coolerTempC(3.4)
                .available(true)
                .build());

        User courierUser2 = userRepository.save(User.builder()
                .email("courier2@resqmeal.org")
                .passwordHash(defaultHash)
                .fullName("Anupam Chaubey (Courier)")
                .phone("+91-9810000007")
                .role(UserRole.COURIER)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
        courierVehicleRepository.save(CourierVehicle.builder()
                .user(courierUser2)
                .vehicleCode("COLD-VAN-02")
                .vehicleType("Insulated Light Van")
                .payloadCapacityKg(180.0)
                .emissionIntensityKgPerKm(0.21)
                .currentLat(28.4690)
                .currentLon(77.5120)
                .depotLat(28.4700)
                .depotLon(77.5050)
                .coolerTempC(3.8)
                .available(true)
                .build());

        // 6. Seed Sample Batches for immediate KPI & workflow visibility
        Instant now = Instant.now();

        SurplusBatch deliveredBatch = surplusBatchRepository.save(SurplusBatch.builder()
                .batchCode("BTH-PILOT01")
                .qrToken("QR-PILOT0001")
                .donor(donor1)
                .station(stn1)
                .title("Prepared Veg Biryani & Dal Trays")
                .foodCategory(FoodCategory.COOKED_MEALS)
                .massKg(42.0)
                .allergens("dairy")
                .dietaryTags("vegetarian")
                .prepTimestamp(now.minus(90, ChronoUnit.MINUTES))
                .status(BatchStatus.DELIVERED)
                .freshnessTier(FreshnessTier.FRESH)
                .rslHours(9.5)
                .thermalExposureEb(0.021)
                .claimedNgo(ngo1)
                .claimedAt(now.minus(65, ChronoUnit.MINUTES))
                .deliveredAt(now.minus(35, ChronoUnit.MINUTES))
                .deliveredMassKg(42.0)
                .build());

        deliveryRouteRepository.save(DeliveryRoute.builder()
                .routeCode("RTE-PILOT01")
                .courier(v1)
                .status(RouteStatus.COMPLETED)
                .totalDistanceKm(4.2)
                .estimatedDurationMin(22.0)
                .solverAlgorithm("ALNS_VRPTW")
                .completedAt(now.minus(35, ChronoUnit.MINUTES))
                .build());

        deliveryFeedbackRepository.save(DeliveryFeedback.builder()
                .batch(deliveredBatch)
                .ngo(ngo1)
                .qualityRating(5)
                .accepted(true)
                .notes("Arrived at 3.6°C in sealed trays; distributed immediately.")
                .build());

        taxReceiptRepository.save(TaxReceipt.builder()
                .receiptNumber("TAX-PILOT01")
                .batch(deliveredBatch)
                .donor(donor1)
                .deliveredMassKg(42.0)
                .estimatedValueUsd(147.0)
                .co2eAvoidedKg(117.6)
                .build());

        // Active available batch ready for NGO claim
        SurplusBatch activeBatch = surplusBatchRepository.save(SurplusBatch.builder()
                .batchCode("BTH-LIVE002")
                .qrToken("QR-LIVE00002")
                .donor(donor2)
                .title("Chilled Organic Milk & Yogurt Crates")
                .foodCategory(FoodCategory.DAIRY)
                .massKg(24.0)
                .allergens("dairy")
                .dietaryTags("vegetarian")
                .prepTimestamp(now.minus(60, ChronoUnit.MINUTES))
                .status(BatchStatus.AVAILABLE_FOR_CLAIM)
                .freshnessTier(FreshnessTier.FRESH)
                .rslHours(18.4)
                .thermalExposureEb(0.008)
                .build());
        matchingService.matchBatchToNgos(activeBatch);

        // Diverted biowaste sample
        surplusBatchRepository.save(SurplusBatch.builder()
                .batchCode("BTH-BIO003")
                .qrToken("QR-BIO000003")
                .donor(donor1)
                .station(stn1)
                .title("Unchilled Buffet Salad Holding")
                .foodCategory(FoodCategory.PRODUCE)
                .massKg(6.0)
                .prepTimestamp(now.minus(5, ChronoUnit.HOURS))
                .status(BatchStatus.DIVERTED_BIOWASTE)
                .freshnessTier(FreshnessTier.UNSAFE)
                .rslHours(1.1)
                .thermalExposureEb(0.312)
                .biowasteDestination("Municipal Composting & Anaerobic Digestion Hub")
                .build());
    }
}
