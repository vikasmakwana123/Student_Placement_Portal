package com.team9.studentplacementportalbackend.admin.service;

import com.team9.studentplacementportalbackend.admin.dao.AdminMetricsDao;
import com.team9.studentplacementportalbackend.admin.dto.AdminAnalyticsResponse;
import com.team9.studentplacementportalbackend.admin.dto.CollegeResponse;
import com.team9.studentplacementportalbackend.admin.dto.CreateCollegeRequest;
import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.AdminProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfile;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.student.dao.PlacementStatus;
import com.team9.studentplacementportalbackend.student.dao.StudentProfileRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminService {
    private final CollegeProfileRepository colleges;
    private final UserAccountRepository users;
    private final CompanyProfileRepository companies;
    private final StudentProfileRepository students;
    private final AdminProfileRepository admins;
    private final AdminMetricsDao metricsDao;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            CollegeProfileRepository colleges,
            UserAccountRepository users,
            CompanyProfileRepository companies,
            StudentProfileRepository students,
            AdminProfileRepository admins,
            AdminMetricsDao metricsDao,
            PasswordEncoder passwordEncoder) {
        this.colleges = colleges;
        this.users = users;
        this.companies = companies;
        this.students = students;
        this.admins = admins;
        this.metricsDao = metricsDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<CollegeResponse> listColleges(String statusFilter) {
        ApprovalStatus status = parseStatus(statusFilter);
        Sort sort = Sort.by(Sort.Direction.ASC, "collegeName");
        List<CollegeProfile> profiles = status == null
                ? colleges.findAll(sort)
                : colleges.findAllByApprovalStatus(status, sort);
        Map<Long, UserAccount> accounts = users.findAllById(
                        profiles.stream().map(CollegeProfile::getUserId).toList())
                .stream()
                .collect(Collectors.toMap(UserAccount::getUserId, Function.identity()));
        return profiles.stream()
                .map(profile -> toResponse(profile, accounts.get(profile.getUserId())))
                .toList();
    }

    @Transactional
    public CollegeResponse createCollege(CreateCollegeRequest request, Long adminId) {
        if (!admins.existsById(adminId)) {
            throw unauthorizedAdmin();
        }
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_EMAIL_EXISTS",
                    "An account with this email already exists");
        }

        UserAccount user = users.saveAndFlush(
                new UserAccount(email, passwordEncoder.encode(request.password()),
                        Role.COLLEGE));
        Long reviewerId = request.approvalStatus() == ApprovalStatus.Pending ? null : adminId;
        CollegeProfile college = colleges.save(new CollegeProfile(
                user.getUserId(), request.collegeName().trim(), trimToNull(request.phoneNo()),
                trimToNull(request.address()), request.approvalStatus(), reviewerId));
        return toResponse(college, user);
    }

    @Transactional
    public CollegeResponse decideCollege(Long collegeId, String status, Long adminId) {
        if (!admins.existsById(adminId)) {
            throw unauthorizedAdmin();
        }
        ApprovalStatus approvalStatus = parseDecision(status);
        CollegeProfile college = colleges.findById(collegeId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "College was not found"));
        college.review(approvalStatus, adminId);
        UserAccount user = users.findById(college.getUserId()).orElse(null);
        return toResponse(college, user);
    }

    @Transactional
    public void deleteCollege(Long collegeId) {
        CollegeProfile college = colleges.findById(collegeId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "College was not found"));
        if (students.existsByCollegeId(collegeId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_CONFLICT",
                    "This college has registered students and cannot be deleted");
        }
        colleges.delete(college);
        users.deleteById(college.getUserId());
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsResponse analytics() {
        long totalStudents = students.count();
        long placedStudents = students.countByPlacementStatus(PlacementStatus.Placed);
        double placementRate = totalStudents == 0 ? 0.0
                : BigDecimal.valueOf(placedStudents)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalStudents), 1, RoundingMode.HALF_UP)
                        .doubleValue();
        return new AdminAnalyticsResponse(
                colleges.count(),
                companies.count(),
                totalStudents,
                metricsDao.countOpenJobs(),
                placementRate);
    }

    private CollegeResponse toResponse(CollegeProfile college, UserAccount user) {
        return new CollegeResponse(
                college.getCollegeId(),
                user == null ? null : user.getEmail(),
                college.getCollegeName(),
                college.getPhoneNo(),
                college.getAddress(),
                college.getApprovalStatus(),
                college.getApprovedBy(),
                college.getCreatedAt());
    }

    private ApprovalStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ApprovalStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "approval_status must be Pending, Approved, or Rejected");
        }
    }

    private ApprovalStatus parseDecision(String value) {
        try {
            return ApprovalStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "approval_status must be Approved or Rejected");
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApiException unauthorizedAdmin() {
        return new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                "A valid admin profile is required");
    }
}
