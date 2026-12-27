package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record StudentInterviewResponse(
        @JsonProperty("interview_id") Long interviewId,
        @JsonProperty("round_name") String roundName,
        @JsonProperty("scheduled_at") Instant scheduledAt,
        @JsonProperty("meeting_link") String meetingLink,
        String status,
        String feedback
) {
}
