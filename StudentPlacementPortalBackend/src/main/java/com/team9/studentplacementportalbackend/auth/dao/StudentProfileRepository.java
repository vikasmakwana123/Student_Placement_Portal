package com.team9.studentplacementportalbackend.auth.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUserId(Long userId);
    boolean existsByCollegeId(Long collegeId);
    long countByPlacementStatus(PlacementStatus placementStatus);
}
