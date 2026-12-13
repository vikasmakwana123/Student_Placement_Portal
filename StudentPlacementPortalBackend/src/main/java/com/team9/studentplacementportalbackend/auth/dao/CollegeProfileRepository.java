package com.team9.studentplacementportalbackend.auth.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

public interface CollegeProfileRepository extends JpaRepository<CollegeProfile, Long> {
    Optional<CollegeProfile> findByUserId(Long userId);
    List<CollegeProfile> findAllByApprovalStatus(ApprovalStatus approvalStatus, Sort sort);
}
