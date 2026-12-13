package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StudentResumeResponse(
        @JsonProperty("resume_url") String resumeUrl
) {
}
