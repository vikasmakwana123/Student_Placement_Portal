package com.team9.studentplacementportalbackend.auth.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.AdminProfile;
import com.team9.studentplacementportalbackend.auth.dao.AdminProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfile;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfile;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.DepartmentRepository;
import com.team9.studentplacementportalbackend.auth.dao.RefreshToken;
import com.team9.studentplacementportalbackend.auth.dao.RefreshTokenRepository;
import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.auth.dto.ChangePasswordRequest;
import com.team9.studentplacementportalbackend.auth.dto.LoginRequest;
import com.team9.studentplacementportalbackend.auth.dto.RegisterRequest;
import com.team9.studentplacementportalbackend.student.dao.StudentProfile;
import com.team9.studentplacementportalbackend.student.dao.StudentProfileRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

import com.team9.studentplacementportalbackend.auth.service.JwtTokenService;

@Service
public class AuthService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserAccountRepository users;
    private final CollegeProfileRepository colleges;
    private final CompanyProfileRepository companies;
    private final StudentProfileRepository students;
    private final AdminProfileRepository admins;
    private final DepartmentRepository departments;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final long refreshTokenDays;

    public AuthService(
            UserAccountRepository users,
            CollegeProfileRepository colleges,
            CompanyProfileRepository companies,
            StudentProfileRepository students,
            AdminProfileRepository admins,
            DepartmentRepository departments,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            @Value("${app.jwt.refresh-token-days:7}") long refreshTokenDays) {
        this.users = users;
        this.colleges = colleges;
        this.companies = companies;
        this.students = students;
        this.admins = admins;
        this.departments = departments;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public Map<String, Object> register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                    "Admin accounts cannot self-register");
        }
        validateRegistration(request);
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_EMAIL_EXISTS",
                    "An account with this email already exists");
        }

        UserAccount user = users.saveAndFlush(
                new UserAccount(email, passwordEncoder.encode(request.password()), request.role()));
        switch (request.role()) {
            case COLLEGE -> colleges.save(new CollegeProfile(user.getUserId(), request.collegeName().trim(),
                    trimToNull(request.phoneNo()), trimToNull(request.address())));
            case COMPANY -> companies.save(new CompanyProfile(user.getUserId(), request.companyName().trim(),
                    trimToNull(request.website()), trimToNull(request.contactPerson()),
                    trimToNull(request.contactPhone()), trimToNull(request.companyDescription())));
            case STUDENT -> students.save(new StudentProfile(user.getUserId(), request.collegeId(),
                    request.departmentId(), request.studentName().trim(), trimToNull(request.phoneNo()),
                    request.graduationYear(), request.cgpa()));
            case ADMIN -> throw new IllegalStateException("Admin registration was already rejected");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user_id", user.getUserId());
        data.put("email", user.getEmail());
        data.put("role", user.getRole().name());
        return data;
    }

    @Transactional
    public AuthSession login(LoginRequest request) {
        UserAccount user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(this::invalidCredentials);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (request.role() != null && request.role() != user.getRole()) {
            throw invalidCredentials();
        }
        return createSession(user);
    }

    @Transactional
    public AuthSession refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidRefreshToken();
        }
        RefreshToken oldToken = refreshTokens.findActiveTokenForUpdate(hashToken(rawRefreshToken))
                .orElseThrow(this::invalidRefreshToken);
        if (!oldToken.getExpiresAt().isAfter(Instant.now())) {
            oldToken.revoke();
            throw invalidRefreshToken();
        }
        oldToken.revoke();
        return createSession(oldToken.getUser());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokens.findActiveTokenForUpdate(hashToken(rawRefreshToken))
                .ifPresent(RefreshToken::revoke);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        UserAccount user = getUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_PASSWORD",
                    "Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_PASSWORD",
                    "New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokens.revokeAllForUser(user);
    }

    private AuthSession createSession(UserAccount user) {
        Long profileId = profileIdFor(user);
        String rawRefreshToken = generateRefreshToken();
        refreshTokens.save(new RefreshToken(user, hashToken(rawRefreshToken),
                Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS)));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("accessToken", jwtTokenService.createAccessToken(user, profileId));
        data.put("role", user.getRole().name());
        data.put("user_id", user.getUserId());
        data.put("profile_id", profileId);
        return new AuthSession(data, rawRefreshToken);
    }

    private Long profileIdFor(UserAccount user) {
        return switch (user.getRole()) {
            case ADMIN -> admins.findByUserId(user.getUserId()).map(AdminProfile::getAdminId)
                    .orElseThrow(this::invalidCredentials);
            case COLLEGE -> colleges.findByUserId(user.getUserId()).map(profile -> {
                if (profile.getApprovalStatus() != ApprovalStatus.Approved) {
                    throw unapprovedCollege();
                }
                return profile.getCollegeId();
            }).orElseThrow(this::invalidCredentials);
            case COMPANY -> companies.findByUserId(user.getUserId()).map(CompanyProfile::getCompanyId)
                    .orElseThrow(this::invalidCredentials);
            case STUDENT -> students.findByUserId(user.getUserId()).map(profile -> {
                if (profile.getApprovalStatus() != ApprovalStatus.Approved) {
                    throw unapprovedStudent();
                }
                return profile.getStudentId();
            }).orElseThrow(this::invalidCredentials);
        };
    }

    private UserAccount getUser(Long userId) {
        return users.findById(userId).orElseThrow(this::invalidCredentials);
    }

    private void validateRegistration(RegisterRequest request) {
        switch (request.role()) {
            case COLLEGE -> requireText(request.collegeName(), "college_name");
            case COMPANY -> requireText(request.companyName(), "company_name");
            case STUDENT -> {
                requireText(request.studentName(), "student_name");
                if (request.collegeId() == null || request.departmentId() == null
                        || request.graduationYear() == null) {
                    throw invalidRegistration("Students must provide college_id, dept_id, and graduation_year");
                }
                if (!colleges.existsById(request.collegeId())
                        || !departments.existsByDeptIdAndCollegeId(
                                request.departmentId(), request.collegeId())) {
                    throw invalidRegistration("The selected college or department does not exist");
                }
                BigDecimal cgpa = request.cgpa();
                if (cgpa != null && (cgpa.compareTo(BigDecimal.ZERO) < 0
                        || cgpa.compareTo(BigDecimal.TEN) > 0)) {
                    throw invalidRegistration("cgpa must be between 0 and 10");
                }
            }
            case ADMIN -> throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                    "Admin accounts cannot self-register");
        }
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw invalidRegistration(field + " is required for this role");
        }
    }

    private ApiException invalidRegistration(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION", message);
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "ERR_UNAUTHORIZED",
                "Email or password is incorrect");
    }

    private ApiException unapprovedCollege() {
        return new ApiException(HttpStatus.FORBIDDEN, "ERR_COLLEGE_NOT_APPROVED",
                "Your college account has not been approved by an administrator. Please contact the administrator for more information.");
    }


    private ApiException unapprovedStudent() {
        return new ApiException(HttpStatus.FORBIDDEN, "ERR_STUDENT_NOT_APPROVED",
                "Your student account is awaiting approval from your college. You can sign in once it has been approved.");
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "ERR_UNAUTHORIZED",
                "Refresh token is invalid or expired");
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[64];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record AuthSession(Map<String, Object> data, String refreshToken) {
    }
}
