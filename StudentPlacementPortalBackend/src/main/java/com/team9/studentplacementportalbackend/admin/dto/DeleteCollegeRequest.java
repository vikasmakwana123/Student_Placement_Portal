package com.team9.studentplacementportalbackend.admin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DeleteCollegeRequest(
        @JsonProperty("college_id") @NotNull @Positive Long collegeId
) {
}
