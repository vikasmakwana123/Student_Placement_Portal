package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DeleteDepartmentRequest(
        @JsonProperty("dept_id") @NotNull @Positive Long departmentId
) {
}
