package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;

import java.util.List;

public record CollegeVerificationResponse(
        @JsonProperty("college_id") Long collegeId,
        @JsonProperty("college_name") String collegeName,
        @JsonProperty("approval_status") ApprovalStatus approvalStatus,
        List<DepartmentResponse> departments
) {
}
