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

    @Column(name = "graduation_year", nullable = false)
    private Integer graduationYear;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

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
}
