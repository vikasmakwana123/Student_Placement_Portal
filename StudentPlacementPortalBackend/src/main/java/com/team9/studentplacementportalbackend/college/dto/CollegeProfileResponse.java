package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;

public record CollegeProfileResponse(
        @JsonProperty("college_id") Long collegeId,
        String email,
        @JsonProperty("college_name") String collegeName,
        @JsonProperty("phone_no") String phoneNo,
        String address,
        @JsonProperty("approval_status") ApprovalStatus approvalStatus
) {
}
