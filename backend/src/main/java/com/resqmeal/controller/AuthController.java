package com.resqmeal.controller;

import com.resqmeal.dto.AuthDtos;
import com.resqmeal.security.UserPrincipal;
import com.resqmeal.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Registration, JWT login, and donor Good Samaritan waiver")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new Donor, NGO, or Courier account")
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password to receive a JWT token")
    public ResponseEntity<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/donor/waiver")
    @PreAuthorize("hasRole('DONOR')")
    @Operation(summary = "Accept Good Samaritan digital liability waiver")
    public ResponseEntity<Map<String, Object>> acceptWaiver(@AuthenticationPrincipal UserPrincipal principal) {
        authService.acceptDonorWaiver(principal.getId());
        return ResponseEntity.ok(Map.of("waiverAccepted", true));
    }
}
