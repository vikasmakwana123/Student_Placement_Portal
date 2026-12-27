package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import com.team9.studentplacementportalbackend.student.dao.PlacementStatus;

import java.math.BigDecimal;

public record CollegeStudentResponse(
        @JsonProperty("student_id") Long studentId,
        String email,
        @JsonProperty("student_name") String studentName,
        @JsonProperty("phone_no") String phoneNo,
        @JsonProperty("department_name") String departmentName,
        @JsonProperty("graduation_year") Integer graduationYear,
        BigDecimal cgpa,
        @JsonProperty("placement_status") PlacementStatus placementStatus,
        @JsonProperty("approval_status") ApprovalStatus approvalStatus
) {
}
