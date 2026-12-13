package com.team9.studentplacementportalbackend.admin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCollegeRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank
        @Size(min = 12, max = 72)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
                message = "must include upper- and lowercase letters, a number, and a symbol")
        String password,
        @JsonProperty("college_name") @NotBlank @Size(max = 255) String collegeName,
        @JsonProperty("phone_no") @Size(max = 20) String phoneNo,
        @Size(max = 2000) String address,
        @JsonProperty("approval_status") @NotNull ApprovalStatus approvalStatus
) {
}
