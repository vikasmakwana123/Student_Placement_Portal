package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.student.dao.SkillLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StudentSkillRequest(
        @JsonProperty("skill_name") @NotBlank @Size(max = 100) String skillName,
        @JsonProperty("proficiency_level") @NotNull SkillLevel proficiencyLevel
) {
}
