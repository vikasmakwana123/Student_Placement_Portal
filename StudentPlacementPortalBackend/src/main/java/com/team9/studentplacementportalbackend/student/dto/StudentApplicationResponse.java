package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record StudentApplicationResponse(
        @JsonProperty("app_id") Long applicationId,
        @JsonProperty("job_id") Long jobId,
        @JsonProperty("job_title") String jobTitle,
        @JsonProperty("company_name") String companyName,
        BigDecimal salary,
        @JsonProperty("application_status") String applicationStatus,
        @JsonProperty("submitted_resume_url") String submittedResumeUrl,
        @JsonProperty("applied_at") Instant appliedAt,
        List<StudentInterviewResponse> interviews
) {
}
