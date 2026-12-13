package com.team9.studentplacementportalbackend.admin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AdminAnalyticsResponse(
        @JsonProperty("total_colleges") long totalColleges,
        @JsonProperty("total_companies") long totalCompanies,
        @JsonProperty("total_students") long totalStudents,
        @JsonProperty("total_active_jobs") long totalActiveJobs,
        @JsonProperty("overall_placement_rate") double overallPlacementRate
) {
}
