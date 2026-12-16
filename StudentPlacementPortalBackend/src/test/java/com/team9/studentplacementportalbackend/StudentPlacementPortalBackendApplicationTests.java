package com.team9.studentplacementportalbackend;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.Department;
import com.team9.studentplacementportalbackend.auth.dao.DepartmentRepository;
import com.team9.studentplacementportalbackend.auth.dao.AdminProfile;
import com.team9.studentplacementportalbackend.auth.dao.AdminProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.auth.dto.LoginRequest;
import com.team9.studentplacementportalbackend.auth.dto.RegisterRequest;
import com.team9.studentplacementportalbackend.auth.service.AuthService;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@SpringBootTest
@AutoConfigureMockMvc
class StudentPlacementPortalBackendApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private CompanyProfileRepository companies;

    @Autowired
    private CollegeProfileRepository colleges;

    @Autowired
    private DepartmentRepository departments;

    @Autowired
    private AdminProfileRepository admins;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void authEndpointsIssueRotateAndClearRefreshCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "COMPANY",
                                  "email": "web@example.com",
                                  "password": "StrongPassword@123",
                                  "company_name": "Web Labs"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("COMPANY"));

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"web@example.com","password":"StrongPassword@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(cookie().exists("refreshToken"))
                .andReturn();
        String accessToken = com.jayway.jsonpath.JsonPath.read(
                login.getResponse().getContentAsString(), "$.data.accessToken");
        var refreshCookie = login.getResponse().getCookie("refreshToken");

        MvcResult refresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .cookie(new MockCookie("refreshToken", refreshCookie.getValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(cookie().exists("refreshToken"))
                .andReturn();
        var rotatedCookie = refresh.getResponse().getCookie("refreshToken");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .cookie(new MockCookie("refreshToken", rotatedCookie.getValue()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(cookie().maxAge("refreshToken", 0));
    }

    @Test
    void passwordChangeRevokesRefreshTokens() throws Exception {
        authService.register(new RegisterRequest(
                Role.COMPANY, "password-change@example.com", "StrongPassword@123",
                null, null, null, null, null, null,
                null, null, null, "Northstar Labs", null, null, null));
        var session = authService.login(new LoginRequest(
                "password-change@example.com", "StrongPassword@123"));

        mockMvc.perform(put("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + session.data().get("accessToken"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "current_password": "StrongPassword@123",
                                  "new_password": "AnotherStrong@456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(cookie().maxAge("refreshToken", 0));

        assertThrows(ApiException.class, () -> authService.refresh(session.refreshToken()));
        assertEquals("COMPANY", authService.login(new LoginRequest(
                "password-change@example.com", "AnotherStrong@456")).data().get("role"));
    }

    @Test
    void registrationCreatesPendingCollegeAndSupportsStudentDepartmentValidation() {
        authService.register(new RegisterRequest(
                Role.COLLEGE, "college@example.com", "StrongPassword@123",
                null, null, null, "9876543210", null, null,
                "North Valley College", null, null, null, null, null, null));
        var college = colleges.findByUserId(
                users.findByEmailIgnoreCase("college@example.com").orElseThrow().getUserId()).orElseThrow();
        var department = departments.save(new Department(college.getCollegeId(), "Computer Science"));
        var studentResult = authService.register(new RegisterRequest(
                Role.STUDENT, "student@example.com", "StrongPassword@123",
                "Aarav Sharma", college.getCollegeId(), department.getDeptId(),
                null, 2027, new java.math.BigDecimal("8.75"),
                null, null, null, null, null, null, null));

        assertEquals("STUDENT", studentResult.get("role"));
    }

    @Test
    void collegeCannotLogInUntilApproved() throws Exception {
        authService.register(new RegisterRequest(
                Role.COLLEGE, "approval-login@example.com", "StrongPassword@123",
                null, null, null, "9876543210", null, null,
                "Approval Login College", null, null, null, null, null, null));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"approval-login@example.com","password":"StrongPassword@123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ERR_COLLEGE_NOT_APPROVED"));

        var user = users.findByEmailIgnoreCase("approval-login@example.com").orElseThrow();
        var college = colleges.findByUserId(user.getUserId()).orElseThrow();
        college.review(ApprovalStatus.Approved, null);
        colleges.save(college);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"approval-login@example.com","password":"StrongPassword@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("COLLEGE"));
    }

    @Test
    void registrationHashesPasswordAndCreatesCompanyProfile() {
        RegisterRequest request = new RegisterRequest(
                Role.COMPANY, "recruiter@example.com", "StrongPassword@123",
                null, null, null, null, null, null,
                null, null, null, "Northstar Labs", "Asha Rao",
                "9876543210", "Product engineering company");

        var result = authService.register(request);
        var account = users.findByEmailIgnoreCase("recruiter@example.com").orElseThrow();

        assertEquals("COMPANY", result.get("role"));
        assertNotEquals("StrongPassword@123", account.getPasswordHash());
        assertNotNull(companies.findByUserId(account.getUserId()).orElseThrow());
    }

    @Test
    void refreshTokenRotationMakesThePreviousTokenUnusable() {
        authService.register(new RegisterRequest(
                Role.COMPANY, "rotation@example.com", "StrongPassword@123",
                null, null, null, null, null, null,
                null, null, null, "Northstar Labs", null, null, null));
        var firstSession = authService.login(new LoginRequest(
                "rotation@example.com", "StrongPassword@123"));

        var rotatedSession = authService.refresh(firstSession.refreshToken());

        assertNotEquals(firstSession.refreshToken(), rotatedSession.refreshToken());
        assertThrows(ApiException.class, () -> authService.refresh(firstSession.refreshToken()));
        assertEquals("COMPANY", rotatedSession.data().get("role"));
    }

    @Test
    void adminSelfRegistrationIsRejected() {
        RegisterRequest request = new RegisterRequest(
                Role.ADMIN, "admin@example.com", "StrongPassword@123",
                null, null, null, null, null, null,
                null, null, null, null, null, null, null);

        assertThrows(ApiException.class, () -> authService.register(request));
    }

    @Test
    void adminCanManageCollegesAndReadAnalytics() throws Exception {
        String password = "AdminPassword@123";
        var adminUser = users.saveAndFlush(new com.team9.studentplacementportalbackend.auth.dao.UserAccount(
                "portal-admin@example.com", passwordEncoder.encode(password), Role.ADMIN));
        var admin = admins.save(new AdminProfile(adminUser.getUserId(), "Portal Admin"));
        String token = (String) authService.login(new LoginRequest(
                "portal-admin@example.com", password)).data().get("accessToken");

        mockMvc.perform(get("/api/v1/admin/analytics"))
                .andExpect(status().isUnauthorized());

        authService.register(new RegisterRequest(
                Role.COMPANY, "non-admin@example.com", "CompanyPassword@123",
                null, null, null, null, null, null,
                null, null, null, "Non-admin Company", null, null, null));
        String companyToken = (String) authService.login(new LoginRequest(
                "non-admin@example.com", "CompanyPassword@123")).data().get("accessToken");
        mockMvc.perform(get("/api/v1/admin/analytics")
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isForbidden());

        MvcResult created = mockMvc.perform(post("/api/v1/admin/colleges")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "direct-college@example.com",
                                  "password": "CollegePassword@123",
                                  "college_name": "Direct College",
                                  "phone_no": "5550100",
                                  "address": "Campus Road",
                                  "approval_status": "Approved"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.approval_status").value("Approved"))
                .andExpect(jsonPath("$.data.approved_by").value(admin.getAdminId()))
                .andReturn();
        Number collegeNumber = com.jayway.jsonpath.JsonPath.read(
                created.getResponse().getContentAsString(), "$.data.college_id");
        long collegeId = collegeNumber.longValue();

        mockMvc.perform(get("/api/v1/admin/colleges")
                        .header("Authorization", "Bearer " + token)
                        .param("approval_status", "Approved"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].email").value("direct-college@example.com"));

        mockMvc.perform(put("/api/v1/admin/colleges/decision")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"college_id": %d, "approval_status": "Rejected"}
                                """.formatted(collegeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approval_status").value("Rejected"))
                .andExpect(jsonPath("$.data.approved_by").value(admin.getAdminId()));

        jdbcTemplate.update("delete from job_postings");
        jdbcTemplate.update(
                "insert into job_postings (job_status, application_deadline) values (?, ?)",
                "Open", Timestamp.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        jdbcTemplate.update(
                "insert into job_postings (job_status, application_deadline) values (?, ?)",
                "Open", Timestamp.from(Instant.now().minus(1, ChronoUnit.DAYS)));
        jdbcTemplate.update(
                "insert into job_postings (job_status, application_deadline) values (?, ?)",
                "Closed", Timestamp.from(Instant.now().plus(1, ChronoUnit.DAYS)));

        mockMvc.perform(get("/api/v1/admin/analytics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total_colleges").isNumber())
                .andExpect(jsonPath("$.data.total_companies").isNumber())
                .andExpect(jsonPath("$.data.total_students").isNumber())
                .andExpect(jsonPath("$.data.total_active_jobs").value(1))
                .andExpect(jsonPath("$.data.overall_placement_rate").isNumber());

        mockMvc.perform(delete("/api/v1/admin/colleges")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"college_id": %d}
                                """.formatted(collegeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.college_id").value(collegeId));
        org.junit.jupiter.api.Assertions.assertTrue(
                users.findByEmailIgnoreCase("direct-college@example.com").isEmpty());
    }

    @Test
    void adminCannotDeleteCollegeWithRegisteredStudents() throws Exception {
        String password = "AdminPassword@456";
        var adminUser = users.saveAndFlush(new com.team9.studentplacementportalbackend.auth.dao.UserAccount(
                "college-protection-admin@example.com", passwordEncoder.encode(password), Role.ADMIN));
        admins.save(new AdminProfile(adminUser.getUserId(), "College Protection Admin"));
        String token = (String) authService.login(new LoginRequest(
                "college-protection-admin@example.com", password)).data().get("accessToken");

        authService.register(new RegisterRequest(
                Role.COLLEGE, "protected-college@example.com", "CollegePassword@123",
                null, null, null, "5550101", null, null,
                "Protected College", null, null, null, null, null, null));
        var collegeUser = users.findByEmailIgnoreCase("protected-college@example.com").orElseThrow();
        var college = colleges.findByUserId(collegeUser.getUserId()).orElseThrow();
        var department = departments.save(new Department(college.getCollegeId(), "Computer Science"));
        authService.register(new RegisterRequest(
                Role.STUDENT, "protected-student@example.com", "StudentPassword@123",
                "Test Student", college.getCollegeId(), department.getDeptId(),
                null, 2027, new java.math.BigDecimal("8.5"),
                null, null, null, null, null, null, null));

        mockMvc.perform(delete("/api/v1/admin/colleges")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"college_id": %d}
                                """.formatted(college.getCollegeId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "This college has registered students and cannot be deleted"));
    }
}
