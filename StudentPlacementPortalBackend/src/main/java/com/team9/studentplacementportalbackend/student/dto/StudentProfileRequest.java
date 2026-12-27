package com.team9.studentplacementportalbackend.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record StudentProfileRequest(
        @JsonProperty("student_name") @NotBlank @Size(max = 150) String studentName,
        @JsonProperty("phone_no") @Size(max = 20) String phoneNo,
        @Size(max = 2000) String address,
        @JsonProperty("graduation_year") @Min(2000) @Max(2100) Integer graduationYear,
        @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
        @JsonProperty("linkedin_url") @Size(max = 2000)
        @Pattern(regexp = "^$|^https?://.+$", message = "must be an http or https URL") String linkedinUrl,
        @JsonProperty("github_url") @Size(max = 2000)
        @Pattern(regexp = "^$|^https?://.+$", message = "must be an http or https URL") String githubUrl
) {
}
