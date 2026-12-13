package com.team9.studentplacementportalbackend.admin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record CollegeDecisionRequest(
        @JsonProperty("college_id") @Positive Long collegeId,
        @JsonProperty("approval_status") @NotBlank
        @Pattern(regexp = "Approved|Rejected", message = "must be Approved or Rejected")
        String approvalStatus
) {
}
