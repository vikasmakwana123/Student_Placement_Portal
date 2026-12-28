package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CompanyJobResponse(
        @JsonProperty("job_id") Long jobId,
        @JsonProperty("job_title") String jobTitle,
        @JsonProperty("job_description") String jobDescription,
        BigDecimal salary,
        @JsonProperty("job_type") String jobType,
        String location,
        @JsonProperty("required_skills") List<String> requiredSkills,
        @JsonProperty("min_cgpa") BigDecimal minimumCgpa,
        @JsonProperty("application_deadline") Instant applicationDeadline,
        @JsonProperty("job_status") String jobStatus,
        @JsonProperty("application_count") int applicationCount,
        @JsonProperty("visibility_scope") String visibilityScope,
        @JsonProperty("college_ids") List<Long> collegeIds,
        @JsonProperty("college_names") List<String> collegeNames
) {
}
