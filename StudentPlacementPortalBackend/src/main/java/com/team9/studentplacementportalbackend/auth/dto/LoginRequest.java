package com.team9.studentplacementportalbackend.auth.dto;

import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 72) String password,
        @JsonProperty("role") Role role
) {
    public LoginRequest(String email, String password) {
        this(email, password, null);
    }
}
