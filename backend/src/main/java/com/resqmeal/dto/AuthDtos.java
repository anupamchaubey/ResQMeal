package com.resqmeal.dto;

import com.resqmeal.enums.UserRole;
import com.resqmeal.enums.VerificationStatus;
import jakarta.validation.constraints.*;
import lombok.*;

public class AuthDtos {

    @Data
    @NoArgsConstructor @AllArgsConstructor
    public static class LoginRequest {
        @NotBlank @Email
        private String email;
        @NotBlank
        private String password;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RegisterRequest {
        @NotBlank @Email
        private String email;
        @NotBlank @Size(min = 6, max = 100)
        private String password;
        @NotBlank @Size(max = 120)
        private String fullName;
        private String phone;
        @NotNull
        private UserRole role;

        // Donor / NGO fields
        private String organizationName;
        private String businessType;
        private String address;
        private Double latitude;
        private Double longitude;
        private Boolean waiverAccepted;

        // NGO specific
        private Double coldStorageCapacityKg;
        private String excludedAllergens;
        private String dietaryRestrictions;

        // Courier specific
        private String vehicleCode;
        private String vehicleType;
        private Double payloadCapacityKg;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AuthResponse {
        private String token;
        private Long userId;
        private String email;
        private String fullName;
        private UserRole role;
        private VerificationStatus verificationStatus;
        private String organizationName;
        private Boolean waiverAccepted;
    }

    @Data
    @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UserSummaryDto {
        private Long id;
        private String email;
        private String fullName;
        private String phone;
        private UserRole role;
        private VerificationStatus verificationStatus;
        private String organizationName;
    }
}
