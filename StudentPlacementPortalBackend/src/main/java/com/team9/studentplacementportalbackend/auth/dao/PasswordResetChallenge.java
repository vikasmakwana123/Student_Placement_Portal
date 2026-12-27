package com.team9.studentplacementportalbackend.auth.dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** At most one per account: a new request overwrites (and so invalidates) the previous one. */
@Entity
@Table(name = "password_reset_challenges")
public class PasswordResetChallenge {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "otp_hash", length = 100)
    private String otpHash;

    @Column(name = "otp_expires_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant otpExpiresAt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Column(name = "issued_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant issuedAt;

    @Column(name = "reset_token_hash", unique = true, length = 64)
    private String resetTokenHash;

    @Column(name = "reset_expires_at")
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant resetExpiresAt;

    protected PasswordResetChallenge() {
    }

    public PasswordResetChallenge(Long userId, String otpHash, Instant issuedAt, Instant otpExpiresAt) {
        this.userId = userId;
        this.otpHash = otpHash;
        this.issuedAt = issuedAt;
        this.otpExpiresAt = otpExpiresAt;
    }

    public Long getUserId() {
        return userId;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public Instant getResetExpiresAt() {
        return resetExpiresAt;
    }

    public boolean canVerify(Instant now, int maxAttempts) {
        return otpHash != null && otpExpiresAt.isAfter(now) && failedAttempts < maxAttempts;
    }

    public void recordFailedAttempt() {
        failedAttempts++;
    }

    /** Consumes the OTP and replaces it with a reset token. */
    public void issueResetToken(String tokenHash, Instant expiresAt) {
        this.otpHash = null;
        this.resetTokenHash = tokenHash;
        this.resetExpiresAt = expiresAt;
    }
}
