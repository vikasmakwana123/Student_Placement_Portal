package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCompanyInterviewRequest(
        @JsonProperty("interview_id") @NotNull Long interviewId,
        @Pattern(regexp = "Scheduled|Completed|Cancelled") String status,
        @Size(max = 5000) String feedback
) {
}
