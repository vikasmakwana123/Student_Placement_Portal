package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DepartmentResponse(
        @JsonProperty("dept_id") Long departmentId,
        @JsonProperty("college_id") Long collegeId,
        @JsonProperty("department_name") String departmentName
) {
}
