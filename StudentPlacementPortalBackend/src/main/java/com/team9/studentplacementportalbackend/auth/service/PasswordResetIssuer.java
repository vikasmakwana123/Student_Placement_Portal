package com.team9.studentplacementportalbackend.auth.service;

import com.team9.studentplacementportalbackend.auth.dao.PasswordResetChallenge;
import com.team9.studentplacementportalbackend.auth.dao.PasswordResetChallengeRepository;
import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * Runs in the background so that the response time of a reset request does not show
 * whether the account exists.
 */
@Component
public class PasswordResetIssuer {
    private static final Logger LOG = LoggerFactory.getLogger(PasswordResetIssuer.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserAccountRepository users;
    private final PasswordResetChallengeRepository challenges;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetMailer mailer;

    public PasswordResetIssuer(UserAccountRepository users, PasswordResetChallengeRepository challenges,
                               PasswordEncoder passwordEncoder, PasswordResetMailer mailer) {
        this.users = users;
        this.challenges = challenges;
        this.passwordEncoder = passwordEncoder;
        this.mailer = mailer;
    }

    @Async
    public void issue(String email, Role role) {
        UserAccount user = users.findByEmailIgnoreCase(email)
                .filter(account -> account.getRole() == role)
                .orElse(null);
        if (user == null) {
            return;
        }
        String otp = "%06d".formatted(SECURE_RANDOM.nextInt(1_000_000));
        Instant now = Instant.now();
        challenges.save(new PasswordResetChallenge(user.getUserId(), passwordEncoder.encode(otp),
                now, now.plusSeconds(PasswordResetService.OTP_SECONDS)));
        try {
            mailer.sendOtp(user.getEmail(), otp);
        } catch (RuntimeException exception) {
            // Log the type only: mail exceptions can carry message content.
            LOG.error("Password reset email could not be sent for user {} ({})",
                    user.getUserId(), exception.getClass().getSimpleName());
        }
    }
}
