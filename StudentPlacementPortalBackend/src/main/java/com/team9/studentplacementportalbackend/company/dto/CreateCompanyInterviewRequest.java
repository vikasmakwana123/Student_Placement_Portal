package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateCompanyInterviewRequest(
        @JsonProperty("app_id") @NotNull Long applicationId,
        @JsonProperty("round_name") @NotBlank @Size(max = 100) String roundName,
        @JsonProperty("scheduled_at") @NotNull @Future Instant scheduledAt,
        @JsonProperty("meeting_link") @Size(max = 2000)
        @Pattern(regexp = "^$|^https?://.+$", message = "must be an http or https URL")
        String meetingLink
) {
}
