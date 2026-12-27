package com.team9.studentplacementportalbackend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetVerifyRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Pattern(regexp = "STUDENT|COLLEGE|COMPANY",
                message = "must be STUDENT, COLLEGE, or COMPANY") String role,
        @NotNull @Pattern(regexp = "\\d{6}", message = "must be a 6-digit code") String otp
) {
}
