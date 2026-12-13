package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record StudentJobResponse(
        @JsonProperty("job_id") Long jobId,
        @JsonProperty("company_id") Long companyId,
        @JsonProperty("company_name") String companyName,
        @JsonProperty("job_title") String jobTitle,
        @JsonProperty("job_description") String jobDescription,
        BigDecimal salary,
        @JsonProperty("job_type") String jobType,
        String location,
        @JsonProperty("required_skills") List<String> requiredSkills,
        @JsonProperty("min_cgpa") BigDecimal minimumCgpa,
        @JsonProperty("application_deadline") Instant applicationDeadline,
        @JsonProperty("is_eligible") boolean eligible
) {
}
