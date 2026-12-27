package com.team9.studentplacementportalbackend.college.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CollegeCompanyApprovalRepository
        extends JpaRepository<CollegeCompanyApproval, CollegeCompanyApprovalId> {
    List<CollegeCompanyApproval> findAllByCollegeIdOrderByReviewedAtDesc(Long collegeId);

    List<CollegeCompanyApproval> findAllByCompanyIdOrderByReviewedAtDesc(Long companyId);

    boolean existsByCollegeIdAndCompanyId(Long collegeId, Long companyId);

    Optional<CollegeCompanyApproval> findByCollegeIdAndCompanyId(Long collegeId, Long companyId);
}
