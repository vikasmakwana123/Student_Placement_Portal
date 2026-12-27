package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.student.dto.StudentInterviewResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentSkillResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CompanyApplicantResponse(
        @JsonProperty("app_id") Long applicationId,
        @JsonProperty("student_id") Long studentId,
        @JsonProperty("student_name") String studentName,
        String email,
        @JsonProperty("phone_no") String phoneNumber,
        @JsonProperty("department_name") String departmentName,
        BigDecimal cgpa,
        @JsonProperty("application_status") String applicationStatus,
        @JsonProperty("submitted_resume_url") String submittedResumeUrl,
        @JsonProperty("applied_at") Instant appliedAt,
        List<StudentSkillResponse> skills,
        List<StudentInterviewResponse> interviews
) {
}
