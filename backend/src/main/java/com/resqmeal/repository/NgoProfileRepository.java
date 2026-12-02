package com.resqmeal.repository;

import com.resqmeal.entity.NgoProfile;
import com.resqmeal.enums.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NgoProfileRepository extends JpaRepository<NgoProfile, Long> {
    Optional<NgoProfile> findByUserId(Long userId);

    @Query("SELECT n FROM NgoProfile n JOIN n.user u WHERE u.verificationStatus = :status")
    List<NgoProfile> findByUserVerificationStatus(VerificationStatus status);
}
