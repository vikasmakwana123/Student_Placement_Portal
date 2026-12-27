package com.team9.studentplacementportalbackend.student.dto;

import java.math.BigDecimal;

public record StudentJobFilters(String jobType, String location, BigDecimal minimumSalary, String search) {
}
