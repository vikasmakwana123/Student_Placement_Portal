package com.team9.studentplacementportalbackend.auth.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.PasswordResetChallenge;
import com.team9.studentplacementportalbackend.auth.dao.PasswordResetChallengeRepository;
import com.team9.studentplacementportalbackend.auth.dao.RefreshTokenRepository;
import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.auth.dto.PasswordResetCompleteRequest;
import com.team9.studentplacementportalbackend.auth.dto.PasswordResetRequest;
import com.team9.studentplacementportalbackend.auth.dto.PasswordResetVerifyRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetService {
    public static final long OTP_SECONDS = 300;
    public static final long RESET_TOKEN_SECONDS = 600;
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserAccountRepository users;
    private final PasswordResetChallengeRepository challenges;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetRequestLimiter limiter;
    private final PasswordResetIssuer issuer;
    private final String dummyHash;

    public PasswordResetService(UserAccountRepository users, PasswordResetChallengeRepository challenges,
                                RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
                                PasswordResetRequestLimiter limiter, PasswordResetIssuer issuer) {
        this.users = users;
        this.challenges = challenges;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.limiter = limiter;
        this.issuer = issuer;
        this.dummyHash = passwordEncoder.encode("no-such-code");
    }

    public String requestOtp(PasswordResetRequest request) {
        String email = normalize(request.email());
        limiter.acquire(email);
        issuer.issue(email, Role.valueOf(request.role()));
        return email;
    }

    // noRollbackFor: a failed attempt must still be counted when the error is thrown.
    @Transactional(noRollbackFor = ApiException.class)
    public String verifyOtp(PasswordResetVerifyRequest request) {
        Role role = Role.valueOf(request.role());
        PasswordResetChallenge challenge = users.findByEmailIgnoreCase(normalize(request.email()))
                .filter(account -> account.getRole() == role)
                .flatMap(account -> challenges.findForUpdate(account.getUserId()))
                .filter(value -> value.canVerify(Instant.now(), MAX_ATTEMPTS))
                .orElse(null);
        // Always do one hash comparison so unknown accounts take about as long as known ones.
        boolean matches = passwordEncoder.matches(
                request.otp(), challenge == null ? dummyHash : challenge.getOtpHash());
        if (challenge == null) {
            throw invalidCode();
        }
        if (!matches) {
            challenge.recordFailedAttempt();
            throw invalidCode();
        }
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String resetToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        challenge.issueResetToken(hash(resetToken), Instant.now().plusSeconds(RESET_TOKEN_SECONDS));
        return resetToken;
    }

    @Transactional
    public void complete(PasswordResetCompleteRequest request) {
        PasswordResetChallenge challenge = challenges.findByResetTokenForUpdate(hash(request.resetToken()))
                .filter(value -> value.getResetExpiresAt().isAfter(Instant.now()))
                .orElseThrow(this::invalidToken);
        UserAccount user = users.findById(challenge.getUserId())
                .filter(account -> account.getRole() != Role.ADMIN)
                .orElseThrow(this::invalidToken);
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_PASSWORD",
                    "New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokens.revokeAllForUser(user);
        challenges.delete(challenge);
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ApiException invalidCode() {
        return new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_OTP",
                "The code is invalid or has expired. Request a new one.");
    }

    private ApiException invalidToken() {
        return new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_RESET_TOKEN",
                "This reset session is invalid or has expired. Start again.");
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
