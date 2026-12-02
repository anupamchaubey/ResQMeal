package com.resqmeal.service;

import com.resqmeal.dto.AuthDtos;
import com.resqmeal.dto.KpiDtos;
import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.entity.IotStation;
import com.resqmeal.entity.User;
import com.resqmeal.enums.CalibrationStatus;
import com.resqmeal.enums.UserRole;
import com.resqmeal.enums.VerificationStatus;
import com.resqmeal.exception.ResourceNotFoundException;
import com.resqmeal.mapper.EntityMapper;
import com.resqmeal.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final IotStationRepository iotStationRepository;
    private final AuditLogRepository auditLogRepository;
    private final KpiService kpiService;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public KpiDtos.AdminOverviewDto getAdminOverview() {
        List<AuthDtos.UserSummaryDto> users = userRepository.findAll().stream()
                .map(u -> {
                    String org = u.getFullName();
                    if (u.getRole() == UserRole.DONOR) {
                        org = donorProfileRepository.findByUserId(u.getId())
                                .map(d -> d.getOrganizationName()).orElse(org);
                    } else if (u.getRole() == UserRole.NGO) {
                        org = ngoProfileRepository.findByUserId(u.getId())
                                .map(n -> n.getOrganizationName()).orElse(org);
                    }
                    return AuthDtos.UserSummaryDto.builder()
                            .id(u.getId())
                            .email(u.getEmail())
                            .fullName(u.getFullName())
                            .phone(u.getPhone())
                            .role(u.getRole())
                            .verificationStatus(u.getVerificationStatus())
                            .organizationName(org)
                            .build();
                })
                .toList();

        List<TelemetryDtos.IotStationDto> stations = iotStationRepository.findAll().stream()
                .map(mapper::toIotStationDto)
                .toList();

        List<KpiDtos.AuditLogDto> logs = auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(mapper::toAuditLogDto)
                .toList();

        return KpiDtos.AdminOverviewDto.builder()
                .kpis(kpiService.getCityKpis())
                .pendingUsers(users)
                .iotStations(stations)
                .recentAuditLogs(logs)
                .build();
    }

    @Transactional
    public AuthDtos.UserSummaryDto updateVerificationStatus(Long adminUserId, Long targetUserId, VerificationStatus status) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setVerificationStatus(status);
        user = userRepository.save(user);

        auditLogService.record(adminUserId, UserRole.ADMIN.name(), "USER_STATUS_UPDATED",
                "User", user.getId(), "Set verification status to " + status + " for " + user.getEmail());

        return AuthDtos.UserSummaryDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole())
                .verificationStatus(user.getVerificationStatus())
                .organizationName(user.getFullName())
                .build();
    }

    @Transactional
    public TelemetryDtos.IotStationDto recalibrateStation(Long adminUserId, Long stationId) {
        IotStation station = iotStationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("IoT station not found"));
        station.setCalibrationStatus(CalibrationStatus.HEALTHY);
        station.setLastCalibratedAt(Instant.now());
        station = iotStationRepository.save(station);

        auditLogService.record(adminUserId, UserRole.ADMIN.name(), "STATION_RECALIBRATED",
                "IotStation", station.getId(), "Clean-air baseline recalibrated for " + station.getStationCode());
        return mapper.toIotStationDto(station);
    }
}
