package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DeleteStudentSkillRequest(
        @JsonProperty("skill_id") @NotNull @Positive Long skillId
) {
}
