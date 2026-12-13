package com.team9.studentplacementportalbackend.auth.dto;

import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RegisterRequest(
        @NotNull Role role,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank
        @Size(min = 12, max = 72)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
                message = "must include upper- and lowercase letters, a number, and a symbol")
        String password,
        @JsonProperty("student_name") @Size(max = 150) String studentName,
        @JsonProperty("college_id") Long collegeId,
        @JsonProperty("dept_id") Long departmentId,
        @JsonProperty("phone_no") @Size(max = 20) String phoneNo,
        @JsonProperty("graduation_year") @Min(2000) @Max(2100) Integer graduationYear,
        @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
        @JsonProperty("college_name") @Size(max = 255) String collegeName,
        @Size(max = 2000) String address,
        @Size(max = 2000) String website,
        @JsonProperty("company_name") @Size(max = 255) String companyName,
        @JsonProperty("contact_person") @Size(max = 150) String contactPerson,
        @JsonProperty("contact_phone") @Size(max = 20) String contactPhone,
        @JsonProperty("company_description") @Size(max = 5000) String companyDescription
) {
}
