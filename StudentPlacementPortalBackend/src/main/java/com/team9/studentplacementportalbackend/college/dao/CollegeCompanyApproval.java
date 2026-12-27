package com.team9.studentplacementportalbackend.college.dao;

import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "college_company_approvals")
@IdClass(CollegeCompanyApprovalId.class)
public class CollegeCompanyApproval {
    @Id
    @Column(name = "college_id")
    private Long collegeId;

    @Id
    @Column(name = "company_id")
    private Long companyId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "approval_status")
    private ApprovalStatus status = ApprovalStatus.Pending;

    @Column(name = "reviewed_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant reviewedAt = Instant.now();

    protected CollegeCompanyApproval() {
    }

    public CollegeCompanyApproval(Long collegeId, Long companyId) {
        this.collegeId = collegeId;
        this.companyId = companyId;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public ApprovalStatus getStatus() {
        return status;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void review(ApprovalStatus status) {
        this.status = status;
        this.reviewedAt = Instant.now();
    }
}
