package com.team9.studentplacementportalbackend.college.dto;

public record DepartmentBreakdownResponse(
        String departmentName,
        long total,
        long placed
) {
}
