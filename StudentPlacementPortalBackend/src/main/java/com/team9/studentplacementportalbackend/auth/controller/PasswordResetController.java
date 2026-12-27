package com.team9.studentplacementportalbackend.auth.controller;

import com.team9.studentplacementportalbackend.api.ApiResponse;
import com.team9.studentplacementportalbackend.auth.dto.PasswordResetCompleteRequest;
import com.team9.studentplacementportalbackend.auth.dto.PasswordResetRequest;
import com.team9.studentplacementportalbackend.auth.dto.PasswordResetVerifyRequest;
import com.team9.studentplacementportalbackend.auth.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/password-reset")
public class PasswordResetController {
    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/request")
    public ApiResponse<Map<String, Object>> request(@Valid @RequestBody PasswordResetRequest request) {
        String email = passwordResetService.requestOtp(request);
        return ApiResponse.success("If an eligible account exists, a verification code has been sent.",
                Map.of("email", email, "expires_in_seconds", PasswordResetService.OTP_SECONDS));
    }

    @PostMapping("/verify")
    public ApiResponse<Map<String, Object>> verify(@Valid @RequestBody PasswordResetVerifyRequest request) {
        String resetToken = passwordResetService.verifyOtp(request);
        return ApiResponse.success("Verification successful.",
                Map.of("reset_token", resetToken,
                        "expires_in_seconds", PasswordResetService.RESET_TOKEN_SECONDS));
    }

    @PostMapping("/complete")
    public ApiResponse<Void> complete(@Valid @RequestBody PasswordResetCompleteRequest request) {
        passwordResetService.complete(request);
        return ApiResponse.success("Password updated successfully. Please sign in again.", null);
    }
}
