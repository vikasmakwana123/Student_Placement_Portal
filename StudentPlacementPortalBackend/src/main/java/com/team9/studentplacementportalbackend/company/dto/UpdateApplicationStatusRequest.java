package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UpdateApplicationStatusRequest(
        @JsonProperty("app_id") @NotNull Long applicationId,
        @JsonProperty("application_status") @NotBlank
        @Pattern(regexp = "Applied|Shortlisted|Interviewing|Offered|Rejected") String applicationStatus
) {
}
