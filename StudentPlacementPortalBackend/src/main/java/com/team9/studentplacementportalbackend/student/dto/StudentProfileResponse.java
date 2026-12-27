package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.student.dao.PlacementStatus;

import java.math.BigDecimal;
import java.util.List;

public record StudentProfileResponse(
        @JsonProperty("student_id") Long studentId,
        String email,
        @JsonProperty("student_name") String studentName,
        @JsonProperty("phone_no") String phoneNo,
        String address,
        @JsonProperty("graduation_year") Integer graduationYear,
        BigDecimal cgpa,
        @JsonProperty("resume_url") String resumeUrl,
        @JsonProperty("linkedin_url") String linkedinUrl,
        @JsonProperty("github_url") String githubUrl,
        @JsonProperty("placement_status") PlacementStatus placementStatus,
        @JsonProperty("college_id") Long collegeId,
        @JsonProperty("college_name") String collegeName,
        @JsonProperty("dept_id") Long departmentId,
        @JsonProperty("department_name") String departmentName,
        List<StudentSkillResponse> skills
) {
}
