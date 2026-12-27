package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record UpdateCompanyJobRequest(
        @JsonProperty("job_id") @NotNull Long jobId,
        @JsonProperty("job_title") @Size(max = 200) String jobTitle,
        @JsonProperty("job_description") @Size(max = 10000) String jobDescription,
        @DecimalMin("0.00") BigDecimal salary,
        @JsonProperty("job_type") @Pattern(regexp = "Internship|Full-time|PPO|Part-time")
        String jobType,
        @Size(max = 150) String location,
        @JsonProperty("required_skills") @Size(max = 50) List<@NotNull @Size(max = 100) String> requiredSkills,
        @JsonProperty("min_cgpa") @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal minimumCgpa,
        @JsonProperty("application_deadline") Instant applicationDeadline,
        @JsonProperty("job_status") @Pattern(regexp = "Open|Closed") String jobStatus,
        @JsonProperty("visibility_scope")
        @Pattern(regexp = "ALL_COLLEGES|SELECTED_COLLEGES|EXCLUDE_SELECTED_COLLEGES") String visibilityScope,
        @JsonProperty("college_ids") List<Long> collegeIds
) {
}
