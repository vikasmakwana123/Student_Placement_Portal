package com.team9.studentplacementportalbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetCompleteRequest(
        @JsonProperty("reset_token") @NotBlank @Size(max = 128) String resetToken,
        @JsonProperty("new_password")
        @NotBlank @Size(min = 12, max = 72)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
                message = "must include upper- and lowercase letters, a number, and a symbol")
        String newPassword
) {
}
