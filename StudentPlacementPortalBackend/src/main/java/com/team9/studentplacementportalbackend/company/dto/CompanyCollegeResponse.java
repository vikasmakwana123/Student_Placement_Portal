package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;

import java.time.Instant;

public record CompanyCollegeResponse(
        @JsonProperty("college_id") Long collegeId,
        @JsonProperty("college_name") String collegeName,
        ApprovalStatus status,
        @JsonProperty("reviewed_at") Instant reviewedAt
) {
}
