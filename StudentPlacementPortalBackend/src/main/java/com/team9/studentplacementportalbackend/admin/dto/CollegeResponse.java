package com.team9.studentplacementportalbackend.admin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;

import java.time.Instant;

public record CollegeResponse(
        @JsonProperty("college_id") Long collegeId,
        String email,
        @JsonProperty("college_name") String collegeName,
        @JsonProperty("phone_no") String phoneNo,
        String address,
        @JsonProperty("approval_status") ApprovalStatus approvalStatus,
        @JsonProperty("approved_by") Long approvedBy,
        @JsonProperty("created_at") Instant createdAt
) {
}
