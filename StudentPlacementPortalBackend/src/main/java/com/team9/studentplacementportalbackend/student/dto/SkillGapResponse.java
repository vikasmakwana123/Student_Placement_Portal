package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record SkillGapResponse(
        @JsonProperty("job_id") Long jobId,
        @JsonProperty("match_percentage") double matchPercentage,
        @JsonProperty("matched_skills") List<SkillMatchResponse> matchedSkills,
        @JsonProperty("missing_skills") List<String> missingSkills
) {
}
