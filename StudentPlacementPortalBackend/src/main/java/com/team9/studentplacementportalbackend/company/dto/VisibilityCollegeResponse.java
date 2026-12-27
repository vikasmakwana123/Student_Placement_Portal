package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VisibilityCollegeResponse(
        @JsonProperty("college_id") Long collegeId,
        @JsonProperty("college_name") String collegeName,
        @JsonProperty("company_access_status") String companyAccessStatus
) {
}
