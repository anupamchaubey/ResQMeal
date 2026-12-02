package com.resqmeal.service;

import com.resqmeal.dto.AuthDtos;
import com.resqmeal.entity.*;
import com.resqmeal.enums.UserRole;
import com.resqmeal.enums.VerificationStatus;
import com.resqmeal.exception.BusinessRuleException;
import com.resqmeal.exception.ConflictException;
import com.resqmeal.exception.ResourceNotFoundException;
import com.resqmeal.repository.*;
import com.resqmeal.security.JwtService;
import com.resqmeal.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final CourierVehicleRepository courierVehicleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail().toLowerCase())) {
            throw new ConflictException("An account with this email already exists.");
        }
        if (req.getRole() == UserRole.ADMIN) {
            throw new BusinessRuleException("Self-registration as ADMIN is not permitted.");
        }

        User user = User.builder()
                .email(req.getEmail().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .fullName(req.getFullName())
                .phone(req.getPhone())
                .role(req.getRole())
                .verificationStatus(VerificationStatus.VERIFIED) // Auto-verified for pilot usability; Admin can suspend
                .build();
        user = userRepository.save(user);

        String orgName = req.getOrganizationName() != null && !req.getOrganizationName().isBlank()
                ? req.getOrganizationName()
                : req.getFullName();
        double lat = req.getLatitude() != null ? req.getLatitude() : 28.5355;
        double lon = req.getLongitude() != null ? req.getLongitude() : 77.3910;
        String address = req.getAddress() != null && !req.getAddress().isBlank()
                ? req.getAddress()
                : "Greater Noida Pilot Zone";

        boolean waiverAccepted = false;
        if (req.getRole() == UserRole.DONOR) {
            waiverAccepted = Boolean.TRUE.equals(req.getWaiverAccepted());
            DonorProfile donor = DonorProfile.builder()
                    .user(user)
                    .organizationName(orgName)
                    .businessType(req.getBusinessType() != null ? req.getBusinessType() : "Restaurant / Hospitality")
                    .address(address)
                    .latitude(lat)
                    .longitude(lon)
                    .waiverAccepted(waiverAccepted)
                    .waiverAcceptedAt(waiverAccepted ? Instant.now() : null)
                    .build();
            donorProfileRepository.save(donor);
        } else if (req.getRole() == UserRole.NGO) {
            double cap = req.getColdStorageCapacityKg() != null ? req.getColdStorageCapacityKg() : 200.0;
            NgoProfile ngo = NgoProfile.builder()
                    .user(user)
                    .organizationName(orgName)
                    .address(address)
                    .latitude(lat)
                    .longitude(lon)
                    .coldStorageCapacityKg(cap)
                    .availableCapacityKg(cap)
                    .excludedAllergens(req.getExcludedAllergens())
                    .dietaryRestrictions(req.getDietaryRestrictions())
                    .build();
            ngoProfileRepository.save(ngo);
        } else if (req.getRole() == UserRole.COURIER) {
            String vCode = req.getVehicleCode() != null && !req.getVehicleCode().isBlank()
                    ? req.getVehicleCode()
                    : "VAN-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            CourierVehicle vehicle = CourierVehicle.builder()
                    .user(user)
                    .vehicleCode(vCode)
                    .vehicleType(req.getVehicleType() != null ? req.getVehicleType() : "Insulated Van")
                    .payloadCapacityKg(req.getPayloadCapacityKg() != null ? req.getPayloadCapacityKg() : 150.0)
                    .currentLat(lat)
                    .currentLon(lon)
                    .depotLat(lat)
                    .depotLon(lon)
                    .build();
            courierVehicleRepository.save(vehicle);
        }

        auditLogService.record(user.getId(), user.getRole().name(), "USER_REGISTERED", "User", user.getId(),
                "Registered " + user.getRole() + " account: " + user.getEmail());

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return AuthDtos.AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .verificationStatus(user.getVerificationStatus())
                .organizationName(orgName)
                .waiverAccepted(waiverAccepted)
                .build();
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail().toLowerCase(), req.getPassword()));
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        String token = jwtService.generateToken(principal);

        String orgName = principal.getFullName();
        Boolean waiverAccepted = null;
        if (principal.getRole() == UserRole.DONOR) {
            DonorProfile dp = donorProfileRepository.findByUserId(principal.getId()).orElse(null);
            if (dp != null) {
                orgName = dp.getOrganizationName();
                waiverAccepted = dp.getWaiverAccepted();
            }
        } else if (principal.getRole() == UserRole.NGO) {
            NgoProfile np = ngoProfileRepository.findByUserId(principal.getId()).orElse(null);
            if (np != null) {
                orgName = np.getOrganizationName();
            }
        }

        return AuthDtos.AuthResponse.builder()
                .token(token)
                .userId(principal.getId())
                .email(principal.getEmail())
                .fullName(principal.getFullName())
                .role(principal.getRole())
                .verificationStatus(principal.getVerificationStatus())
                .organizationName(orgName)
                .waiverAccepted(waiverAccepted)
                .build();
    }

    @Transactional
    public void acceptDonorWaiver(Long userId) {
        DonorProfile donor = donorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
        donor.setWaiverAccepted(true);
        donor.setWaiverAcceptedAt(Instant.now());
        donorProfileRepository.save(donor);
        auditLogService.record(userId, UserRole.DONOR.name(), "WAIVER_ACCEPTED", "DonorProfile", donor.getId(),
                "Good Samaritan digital liability waiver accepted");
    }
}
