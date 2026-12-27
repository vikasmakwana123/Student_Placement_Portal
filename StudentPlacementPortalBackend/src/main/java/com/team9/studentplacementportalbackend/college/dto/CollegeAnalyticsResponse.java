package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public record CollegeAnalyticsResponse(
        @JsonProperty("total_students") long totalStudents,
        @JsonProperty("placed_students") long placedStudents,
        @JsonProperty("placement_percentage") double placementPercentage,
        @JsonProperty("highest_package") BigDecimal highestPackage,
        @JsonProperty("average_package") BigDecimal averagePackage,
        @JsonProperty("department_breakdown") List<DepartmentBreakdownResponse> departmentBreakdown
) {
}
