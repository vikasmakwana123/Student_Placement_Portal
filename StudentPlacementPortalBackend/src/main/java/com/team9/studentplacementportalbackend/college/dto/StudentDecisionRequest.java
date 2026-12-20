package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record StudentDecisionRequest(
        @JsonProperty("student_id") @NotNull @Positive Long studentId,
        @NotBlank @Pattern(regexp = "Approved|Rejected",
                message = "must be Approved or Rejected") String status
) {
}
