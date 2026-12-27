package com.team9.studentplacementportalbackend.student.dao;

import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "students")
public class StudentProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "dept_id", nullable = false)
    private Long departmentId;

    @Column(name = "student_name", nullable = false, length = 150)
    private String studentName;

    @Column(name = "phone_no", length = 20)
    private String phoneNo;

    @Column(columnDefinition = "text")
    private String address;

    @Column(name = "resume_url", columnDefinition = "text")
    private String resumeUrl;

    @Column(name = "linkedin_url", columnDefinition = "text")
    private String linkedinUrl;

    @Column(name = "github_url", columnDefinition = "text")
    private String githubUrl;

    @Column(name = "graduation_year", nullable = false)
    private Integer graduationYear;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "approval_status", nullable = false,
            columnDefinition = "approval_status default 'Approved'")
    private ApprovalStatus approvalStatus = ApprovalStatus.Pending;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "placement_status", nullable = false, columnDefinition = "placement_status")
    private PlacementStatus placementStatus = PlacementStatus.Unplaced;

    @Column(name = "created_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant createdAt = Instant.now();

    protected StudentProfile() {
    }

    public StudentProfile(Long userId, Long collegeId, Long departmentId, String studentName,
                          String phoneNo, Integer graduationYear, BigDecimal cgpa) {
        this.userId = userId;
        this.collegeId = collegeId;
        this.departmentId = departmentId;
        this.studentName = studentName;
        this.phoneNo = phoneNo;
        this.graduationYear = graduationYear;
        this.cgpa = cgpa;
    }

    public Long getStudentId() {
        return studentId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getPhoneNo() {
        return phoneNo;
    }

    public String getAddress() {
        return address;
    }

    public String getResumeUrl() {
        return resumeUrl;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public Integer getGraduationYear() {
        return graduationYear;
    }

    public BigDecimal getCgpa() {
        return cgpa;
    }

    public ApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public PlacementStatus getPlacementStatus() {
        return placementStatus;
    }

    public void review(ApprovalStatus approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public void updateProfile(String studentName, String phoneNo, String address,
                              Integer graduationYear, BigDecimal cgpa,
                              String linkedinUrl, String githubUrl) {
        this.studentName = studentName;
        if (phoneNo != null) {
            this.phoneNo = blankToNull(phoneNo);
        }
        if (address != null) {
            this.address = blankToNull(address);
        }
        if (graduationYear != null) {
            this.graduationYear = graduationYear;
        }
        if (cgpa != null) {
            this.cgpa = cgpa;
        }
        if (linkedinUrl != null) {
            this.linkedinUrl = blankToNull(linkedinUrl);
        }
        if (githubUrl != null) {
            this.githubUrl = blankToNull(githubUrl);
        }
    }

    public void setResumeUrl(String resumeUrl) {
        this.resumeUrl = resumeUrl;
    }

    private String blankToNull(String value) {
        return value.isBlank() ? null : value;
    }
}
