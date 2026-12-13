package com.team9.studentplacementportalbackend.auth.dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "colleges")
public class CollegeProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "college_id")
    private Long collegeId;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "college_name", nullable = false, length = 255)
    private String collegeName;

    @Column(name = "phone_no", length = 20)
    private String phoneNo;

    @Column(columnDefinition = "text")
    private String address;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "approval_status", nullable = false, columnDefinition = "approval_status")
    private ApprovalStatus approvalStatus = ApprovalStatus.Pending;

    @Column(name = "created_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant createdAt = Instant.now();

    protected CollegeProfile() {
    }

    public CollegeProfile(Long userId, String collegeName, String phoneNo, String address) {
        this.userId = userId;
        this.collegeName = collegeName;
        this.phoneNo = phoneNo;
        this.address = address;
    }

    public CollegeProfile(Long userId, String collegeName, String phoneNo, String address,
                          ApprovalStatus approvalStatus, Long approvedBy) {
        this(userId, collegeName, phoneNo, address);
        this.approvalStatus = approvalStatus;
        this.approvedBy = approvedBy;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getApprovedBy() {
        return approvedBy;
    }

    public String getCollegeName() {
        return collegeName;
    }

    public String getPhoneNo() {
        return phoneNo;
    }

    public String getAddress() {
        return address;
    }

    public ApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void review(ApprovalStatus approvalStatus, Long adminId) {
        this.approvalStatus = approvalStatus;
        this.approvedBy = adminId;
    }
}
