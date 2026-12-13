package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.student.dao.SkillLevel;

public record StudentSkillResponse(
        @JsonProperty("skill_id") Long skillId,
        @JsonProperty("skill_name") String skillName,
        @JsonProperty("proficiency_level") SkillLevel proficiencyLevel
) {
}
