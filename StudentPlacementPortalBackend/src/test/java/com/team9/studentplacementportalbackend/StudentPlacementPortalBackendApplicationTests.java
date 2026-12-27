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
import com.team9.studentplacementportalbackend.college.dao.CollegeCompanyApproval;
import com.team9.studentplacementportalbackend.college.dao.CollegeCompanyApprovalRepository;
import com.team9.studentplacementportalbackend.auth.dto.LoginRequest;
import com.team9.studentplacementportalbackend.auth.dto.RegisterRequest;
import com.team9.studentplacementportalbackend.auth.service.AuthService;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockCookie;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

@SpringBootTest(properties = "app.student.resume-storage-directory=target/test-resumes")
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

    @Autowired
    private CollegeCompanyApprovalRepository collegeApprovals;

    @AfterEach
    void cleanResumeTestFiles() throws Exception {
        Path resumeDirectory = Path.of("target/test-resumes").toAbsolutePath().normalize();
        if (!Files.isDirectory(resumeDirectory)) {
            return;
        }
        try (Stream<Path> files = Files.list(resumeDirectory)) {
            for (Path file : files.toList()) {
                if (file.getFileName().toString().matches("[0-9a-fA-F-]{36}\\.pdf")) {
                    Files.deleteIfExists(file);
                }
            }
        }
        Files.deleteIfExists(resumeDirectory);
    }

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
    void roleSpecificLoginRejectsValidCredentialsForAnotherRole() throws Exception {
        String password = "CompanyPassword@123";
        authService.register(new RegisterRequest(
                Role.COMPANY, "role-check@example.com", password,
                null, null, null, null, null, null,
                null, null, null, "Role Check Company", null, null, null));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "role-check@example.com",
                                  "password": "CompanyPassword@123",
                                  "role": "STUDENT"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email or password is incorrect"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "role-check@example.com",
                                  "password": "CompanyPassword@123",
                                  "role": "COMPANY"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("COMPANY"));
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
        assertEquals("Pending", jdbcTemplate.queryForObject(
                "select approval_status from students where user_id = ?",
                String.class, users.findByEmailIgnoreCase("student@example.com").orElseThrow().getUserId()));
    }

    @Test
    void studentCannotLogInUntilTheirCollegeApprovesThem() throws Exception {
        authService.register(new RegisterRequest(
                Role.COLLEGE, "student-approval-college@example.com", "CollegePassword@789",
                null, null, null, "5550108", null, null,
                "Student Approval College", null, null, null, null, null, null));
        var collegeUser = users.findByEmailIgnoreCase("student-approval-college@example.com").orElseThrow();
        var college = colleges.findByUserId(collegeUser.getUserId()).orElseThrow();
        college.review(ApprovalStatus.Approved, null);
        colleges.saveAndFlush(college);
        var department = departments.saveAndFlush(
                new Department(college.getCollegeId(), "Computer Science"));
        String collegeToken = (String) authService.login(new LoginRequest(
                "student-approval-college@example.com", "CollegePassword@789"))
                .data().get("accessToken");

        authService.register(new RegisterRequest(
                Role.STUDENT, "approval-student@example.com", "StudentPassword@789",
                "Approval Student", college.getCollegeId(), department.getDeptId(),
                null, 2027, new java.math.BigDecimal("8.5"),
                null, null, null, null, null, null, null));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"approval-student@example.com","password":"StudentPassword@789"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ERR_STUDENT_NOT_APPROVED"));

        MvcResult students = mockMvc.perform(get("/api/v1/college/students")
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].approval_status").value("Pending"))
                .andReturn();
        Number studentNumber = com.jayway.jsonpath.JsonPath.read(
                students.getResponse().getContentAsString(), "$.data[0].student_id");
        long studentId = studentNumber.longValue();

        mockMvc.perform(put("/api/v1/college/students/decision")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"student_id": %d, "status": "Approved"}
                                """.formatted(studentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approval_status").value("Approved"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"approval-student@example.com","password":"StudentPassword@789"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("STUDENT"));

        mockMvc.perform(put("/api/v1/college/students/decision")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"student_id": %d, "status": "Rejected"}
                                """.formatted(studentId)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"approval-student@example.com","password":"StudentPassword@789"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ERR_STUDENT_NOT_APPROVED"));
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

    @Test
    void approvedCollegeCanManageDepartmentsCompaniesStudentsAndAnalytics() throws Exception {
        String collegePassword = "CollegePassword@789";
        authService.register(new RegisterRequest(
                Role.COLLEGE, "college-dashboard@example.com", collegePassword,
                null, null, null, "5550102", null, null,
                "Dashboard College", null, null, null, null, null, null));
        var collegeUser = users.findByEmailIgnoreCase("college-dashboard@example.com").orElseThrow();
        var college = colleges.findByUserId(collegeUser.getUserId()).orElseThrow();
        var adminUser = users.saveAndFlush(new com.team9.studentplacementportalbackend.auth.dao.UserAccount(
                "college-review-admin@example.com",
                passwordEncoder.encode("AdminPassword@789"), Role.ADMIN));
        var admin = admins.save(new AdminProfile(adminUser.getUserId(), "College Review Admin"));
        college.review(ApprovalStatus.Approved, admin.getAdminId());
        colleges.saveAndFlush(college);
        String collegeToken = (String) authService.login(new LoginRequest(
                "college-dashboard@example.com", collegePassword)).data().get("accessToken");

        MvcResult createdDepartment = mockMvc.perform(post("/api/v1/college/departments")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"department_name":"Computer Science"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.department_name").value("Computer Science"))
                .andReturn();
        Number departmentNumber = com.jayway.jsonpath.JsonPath.read(
                createdDepartment.getResponse().getContentAsString(), "$.data.dept_id");
        long departmentId = departmentNumber.longValue();

        authService.register(new RegisterRequest(
                Role.COMPANY, "college-request-company@example.com", "CompanyPassword@789",
                null, null, null, null, null, null,
                null, null, null, "College Request Company", null, null, null));
        var companyUser = users.findByEmailIgnoreCase("college-request-company@example.com").orElseThrow();
        var company = companies.findByUserId(companyUser.getUserId()).orElseThrow();
        collegeApprovals.saveAndFlush(new CollegeCompanyApproval(college.getCollegeId(), company.getCompanyId()));

        mockMvc.perform(get("/api/v1/college/companies")
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("Pending"))
                .andExpect(jsonPath("$.data[0].email").value("college-request-company@example.com"));

        mockMvc.perform(put("/api/v1/college/companies/decision")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"company_id": %d, "status": "Approved"}
                                """.formatted(company.getCompanyId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("Approved"));

        authService.register(new RegisterRequest(
                Role.STUDENT, "placed-student@example.com", "StudentPassword@789",
                "Placed Student", college.getCollegeId(), departmentId,
                null, 2027, new java.math.BigDecimal("8.5"),
                null, null, null, null, null, null, null));
        authService.register(new RegisterRequest(
                Role.STUDENT, "unplaced-student@example.com", "StudentPassword@789",
                "Unplaced Student", college.getCollegeId(), departmentId,
                null, 2027, new java.math.BigDecimal("7.5"),
                null, null, null, null, null, null, null));

        jdbcTemplate.update(
                "update students set placement_status = ? where user_id = ?",
                "Placed", users.findByEmailIgnoreCase("placed-student@example.com")
                        .orElseThrow().getUserId());
        jdbcTemplate.update("delete from applications");
        jdbcTemplate.update("delete from job_postings");
        jdbcTemplate.update(
                "insert into job_postings (job_status, application_deadline, salary) values (?, ?, ?)",
                "Open", Timestamp.from(Instant.now().plus(1, ChronoUnit.DAYS)),
                new java.math.BigDecimal("1200000"));
        Long jobId = jdbcTemplate.queryForObject("select max(job_id) from job_postings", Long.class);
        Long placedStudentId = jdbcTemplate.queryForObject(
                "select student_id from students where user_id = ?",
                Long.class,
                users.findByEmailIgnoreCase("placed-student@example.com").orElseThrow().getUserId());
        jdbcTemplate.update(
                "insert into applications (student_id, job_id, application_status) values (?, ?, ?)",
                placedStudentId, jobId, "Offered");

        mockMvc.perform(get("/api/v1/college/students")
                        .header("Authorization", "Bearer " + collegeToken)
                        .param("dept_id", String.valueOf(departmentId))
                        .param("placement_status", "Placed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].student_name").value("Placed Student"));

        mockMvc.perform(get("/api/v1/college/analytics")
                        .header("Authorization", "Bearer " + collegeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total_students").value(2))
                .andExpect(jsonPath("$.data.placed_students").value(1))
                .andExpect(jsonPath("$.data.placement_percentage").value(50.0))
                .andExpect(jsonPath("$.data.highest_package").value(1200000.0))
                .andExpect(jsonPath("$.data.department_breakdown[0].total").value(2))
                .andExpect(jsonPath("$.data.department_breakdown[0].placed").value(1));

        mockMvc.perform(delete("/api/v1/college/departments")
                        .header("Authorization", "Bearer " + collegeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dept_id": %d}
                                """.formatted(departmentId)))
                .andExpect(status().isConflict());
    }

    @Test
    void publicCollegeVerificationReturnsCollegeAndDepartmentIds() throws Exception {
        authService.register(new RegisterRequest(
                Role.COLLEGE, "college-directory@example.com", "CollegePassword@789",
                null, null, null, "5550104", null, null,
                "Directory College", null, null, null, null, null, null));
        var collegeUser = users.findByEmailIgnoreCase("college-directory@example.com").orElseThrow();
        var college = colleges.findByUserId(collegeUser.getUserId()).orElseThrow();
        var department = departments.saveAndFlush(
                new Department(college.getCollegeId(), "Computer Science"));

        mockMvc.perform(get("/api/v1/colleges/verify")
                        .param("college_id", String.valueOf(college.getCollegeId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.college_id").value(college.getCollegeId()))
                .andExpect(jsonPath("$.data.college_name").value("Directory College"))
                .andExpect(jsonPath("$.data.approval_status").value("Pending"))
                .andExpect(jsonPath("$.data.departments[0].dept_id").value(department.getDeptId()))
                .andExpect(jsonPath("$.data.departments[0].department_name")
                        .value("Computer Science"));
    }

    @Test
    void companyCanManageCollegeAccessJobsApplicantsAndInterviews() throws Exception {
        String companyPassword = "CompanyPassword@789";
        authService.register(new RegisterRequest(
                Role.COMPANY, "company-workflow@example.com", companyPassword,
                null, null, null, null, null, null,
                null, null, null, "Workflow Company", null, null, null));
        var companyUser = users.findByEmailIgnoreCase("company-workflow@example.com").orElseThrow();
        var company = companies.findByUserId(companyUser.getUserId()).orElseThrow();
        String companyToken = (String) authService.login(new LoginRequest(
                "company-workflow@example.com", companyPassword)).data().get("accessToken");

        authService.register(new RegisterRequest(
                Role.COLLEGE, "company-workflow-college@example.com", "CollegePassword@789",
                null, null, null, "5550105", null, null,
                "Workflow College", null, null, null, null, null, null));
        var collegeUser = users.findByEmailIgnoreCase("company-workflow-college@example.com")
                .orElseThrow();
        var college = colleges.findByUserId(collegeUser.getUserId()).orElseThrow();
        jdbcTemplate.update("update colleges set approval_status = ? where college_id = ?",
                "Approved", college.getCollegeId());
        var department = departments.saveAndFlush(
                new Department(college.getCollegeId(), "Computer Science"));

        mockMvc.perform(put("/api/v1/company/profile")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company_name": "Workflow Tech",
                                  "website": "https://workflow.example",
                                  "contact_person": "Recruiter",
                                  "contact_phone": "5550198",
                                  "company_description": "Recruiting workflow test."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.company_name").value("Workflow Tech"));

        mockMvc.perform(post("/api/v1/company/college-requests")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"college_id": %d}
                                """.formatted(college.getCollegeId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("Pending"));
        mockMvc.perform(get("/api/v1/company/college-requests")
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].college_name").value("Workflow College"));
        var access = collegeApprovals.findByCollegeIdAndCompanyId(
                college.getCollegeId(), company.getCompanyId()).orElseThrow();
        access.review(ApprovalStatus.Approved);
        collegeApprovals.saveAndFlush(access);

        Instant deadline = Instant.now().plus(3, ChronoUnit.DAYS);
        MvcResult createdJob = mockMvc.perform(post("/api/v1/company/jobs")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "job_title": "Backend Developer",
                                  "job_description": "Build Java services.",
                                  "salary": 1200000,
                                  "job_type": "Full-time",
                                  "location": "Mumbai",
                                  "required_skills": ["Java", "Spring Boot"],
                                  "min_cgpa": 7.5,
                                  "application_deadline": "%s"
                                }
                                """.formatted(deadline)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.job_status").value("Open"))
                .andExpect(jsonPath("$.data.required_skills[0]").value("Java"))
                .andReturn();
        Number jobNumber = com.jayway.jsonpath.JsonPath.read(
                createdJob.getResponse().getContentAsString(), "$.data.job_id");
        long jobId = jobNumber.longValue();

        mockMvc.perform(put("/api/v1/company/jobs")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d, "job_title": "Senior Backend Developer"}
                                """.formatted(jobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.job_title").value("Senior Backend Developer"));

        String studentPassword = "StudentPassword@789";
        authService.register(new RegisterRequest(
                Role.STUDENT, "company-workflow-student@example.com", studentPassword,
                "Workflow Student", college.getCollegeId(), department.getDeptId(),
                null, 2027, new java.math.BigDecimal("8.5"),
                null, null, null, null, null, null, null));
        approveStudent("company-workflow-student@example.com");
        String studentToken = (String) authService.login(new LoginRequest(
                "company-workflow-student@example.com", studentPassword))
                .data().get("accessToken");
        mockMvc.perform(post("/api/v1/student/skills")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"skill_name":"Java","proficiency_level":"Advanced"}
                                """))
                .andExpect(status().isCreated());
        MockMultipartFile resume = new MockMultipartFile(
                "file", "student-resume.pdf", "application/pdf",
                "%PDF-1.4\nStudent resume".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart("/api/v1/student/resume")
                        .file(resume)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        MvcResult createdApplication = mockMvc.perform(post("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(jobId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.application_status").value("Applied"))
                .andReturn();
        Number applicationNumber = com.jayway.jsonpath.JsonPath.read(
                createdApplication.getResponse().getContentAsString(), "$.data.app_id");
        long applicationId = applicationNumber.longValue();

        mockMvc.perform(post("/api/v1/company/jobs/applicants")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(jobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].student_name").value("Workflow Student"))
                .andExpect(jsonPath("$.data[0].skills[0].skill_name").value("Java"))
                .andExpect(jsonPath("$.data[0].submitted_resume_url").isNotEmpty());
        mockMvc.perform(get("/api/v1/company/applications/%d/resume".formatted(applicationId))
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(put("/api/v1/company/applications/status")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"app_id": %d, "application_status": "Shortlisted"}
                                """.formatted(applicationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application_status").value("Shortlisted"));

        Instant interviewTime = Instant.now().plus(1, ChronoUnit.DAYS);
        MvcResult createdInterview = mockMvc.perform(post("/api/v1/company/interviews")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "app_id": %d,
                                  "round_name": "Technical Round",
                                  "scheduled_at": "%s",
                                  "meeting_link": "https://meet.example/interview"
                                }
                                """.formatted(applicationId, interviewTime)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("Scheduled"))
                .andReturn();
        Number interviewNumber = com.jayway.jsonpath.JsonPath.read(
                createdInterview.getResponse().getContentAsString(), "$.data.interview_id");
        mockMvc.perform(put("/api/v1/company/interviews")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "interview_id": %d,
                                  "status": "Completed",
                                  "feedback": "Strong fundamentals."
                                }
                                """.formatted(interviewNumber.longValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("Completed"))
                .andExpect(jsonPath("$.data.feedback").value("Strong fundamentals."));
        mockMvc.perform(get("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].interviews[0].status").value("Completed"));

        authService.register(new RegisterRequest(
                Role.COMPANY, "company-workflow-other@example.com", "CompanyPassword@789",
                null, null, null, null, null, null,
                null, null, null, "Other Company", null, null, null));
        String otherCompanyToken = (String) authService.login(new LoginRequest(
                "company-workflow-other@example.com", "CompanyPassword@789"))
                .data().get("accessToken");
        mockMvc.perform(put("/api/v1/company/jobs")
                        .header("Authorization", "Bearer " + otherCompanyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d, "job_title": "Stolen update"}
                                """.formatted(jobId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/company/jobs")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(jobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.job_status").value("Closed"));
    }

    @Test
    void studentEndpointsManageProfileSkillsResumeJobsAndApplications() throws Exception {
        authService.register(new RegisterRequest(
                Role.COLLEGE, "student-module-college@example.com", "CollegePassword@789",
                null, null, null, "5550103", null, null,
                "Student Module College", null, null, null, null, null, null));
        var collegeUser = users.findByEmailIgnoreCase("student-module-college@example.com").orElseThrow();
        var college = colleges.findByUserId(collegeUser.getUserId()).orElseThrow();
        var department = departments.save(new Department(college.getCollegeId(), "Engineering"));

        authService.register(new RegisterRequest(
                Role.COMPANY, "student-module-company@example.com", "CompanyPassword@789",
                null, null, null, null, null, null,
                null, null, null, "Student Module Company", null, null, null));
        var companyUser = users.findByEmailIgnoreCase("student-module-company@example.com").orElseThrow();
        var company = companies.findByUserId(companyUser.getUserId()).orElseThrow();
        var approval = new CollegeCompanyApproval(college.getCollegeId(), company.getCompanyId());
        approval.review(ApprovalStatus.Approved);
        collegeApprovals.saveAndFlush(approval);

        String studentPassword = "StudentPassword@789";
        authService.register(new RegisterRequest(
                Role.STUDENT, "student-module@example.com", studentPassword,
                "Original Student", college.getCollegeId(), department.getDeptId(),
                null, 2027, new java.math.BigDecimal("8.50"),
                null, null, null, null, null, null, null));
        approveStudent("student-module@example.com");
        String studentToken = (String) authService.login(new LoginRequest(
                "student-module@example.com", studentPassword)).data().get("accessToken");

        mockMvc.perform(get("/api/v1/student/profile")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.college_name").value("Student Module College"))
                .andExpect(jsonPath("$.data.department_name").value("Engineering"))
                .andExpect(jsonPath("$.data.placement_status").value("Unplaced"));

        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "student_name": "Updated Student",
                                  "phone_no": "5550199",
                                  "address": "Mumbai",
                                  "cgpa": 8.75,
                                  "linkedin_url": "https://linkedin.com/in/updated",
                                  "github_url": "https://github.com/updated"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.student_name").value("Updated Student"))
                .andExpect(jsonPath("$.data.cgpa").value(8.75));

        mockMvc.perform(post("/api/v1/student/skills")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"skill_name":"Java","proficiency_level":"Intermediate"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.skill_name").value("Java"));
        mockMvc.perform(post("/api/v1/student/skills")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"skill_name":"java","proficiency_level":"Advanced"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.proficiency_level").value("Advanced"));

        MockMultipartFile resumeFile = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf",
                "%PDF-1.4\nStudent resume".getBytes(StandardCharsets.US_ASCII));
        MvcResult resumeUpload = mockMvc.perform(multipart("/api/v1/student/resume")
                        .file(resumeFile)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resume_url").isNotEmpty())
                .andReturn();
        String resumeUrl = com.jayway.jsonpath.JsonPath.read(
                resumeUpload.getResponse().getContentAsString(), "$.data.resume_url");
        mockMvc.perform(get(resumeUrl)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        authService.register(new RegisterRequest(
                Role.STUDENT, "other-student@example.com", "OtherStudentPassword@789",
                "Other Student", college.getCollegeId(), department.getDeptId(),
                null, 2027, new java.math.BigDecimal("7.0"),
                null, null, null, null, null, null, null));
        approveStudent("other-student@example.com");
        String otherStudentToken = (String) authService.login(new LoginRequest(
                "other-student@example.com", "OtherStudentPassword@789")).data().get("accessToken");
        mockMvc.perform(get(resumeUrl)
                        .header("Authorization", "Bearer " + otherStudentToken))
                .andExpect(status().isNotFound());

        jdbcTemplate.update("delete from applications");
        jdbcTemplate.update("delete from job_postings");
        long eligibleJobId = insertJob(
                company.getCompanyId(), "Backend Engineer", "Full-time", "Mumbai",
                new String[]{"Java", "Spring Boot"}, new java.math.BigDecimal("7.5"),
                Instant.now().plus(2, ChronoUnit.DAYS), "Open", new java.math.BigDecimal("1200000"));
        long expiredJobId = insertJob(
                company.getCompanyId(), "Expired Engineer", "Full-time", "Mumbai",
                new String[]{"Java"}, new java.math.BigDecimal("7.0"),
                Instant.now().minus(1, ChronoUnit.DAYS), "Open", new java.math.BigDecimal("800000"));
        long highCgpaJobId = insertJob(
                company.getCompanyId(), "Advanced Engineer", "Full-time", "Mumbai",
                new String[]{"Java"}, new java.math.BigDecimal("9.0"),
                Instant.now().plus(2, ChronoUnit.DAYS), "Open", new java.math.BigDecimal("1500000"));

        mockMvc.perform(get("/api/v1/student/jobs")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("job_type", "Full-time")
                        .param("location", "Mum")
                        .param("min_salary", "600000")
                        .param("search", "Backend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].job_id").value(eligibleJobId))
                .andExpect(jsonPath("$.data[0].is_eligible").value(true));

        mockMvc.perform(post("/api/v1/student/jobs/skill-gap")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(eligibleJobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.match_percentage").value(50.0))
                .andExpect(jsonPath("$.data.matched_skills[0].skill_name").value("Java"))
                .andExpect(jsonPath("$.data.missing_skills[0]").value("Spring Boot"));

        mockMvc.perform(post("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(expiredJobId)))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(highCgpaJobId)))
                .andExpect(status().isForbidden());

        MvcResult application = mockMvc.perform(post("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(eligibleJobId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.application_status").value("Applied"))
                .andExpect(jsonPath("$.data.submitted_resume_url").value(resumeUrl))
                .andReturn();
        Number appNumber = com.jayway.jsonpath.JsonPath.read(
                application.getResponse().getContentAsString(), "$.data.app_id");
        jdbcTemplate.update("""
                insert into interviews (app_id, round_name, scheduled_at, meeting_link, status, feedback)
                values (?, ?, ?, ?, ?, ?)
                """, appNumber.longValue(), "Technical Round",
                Timestamp.from(Instant.now().plus(1, ChronoUnit.DAYS)),
                "https://meet.example.com/round", "Scheduled", null);

        mockMvc.perform(post("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"job_id": %d}
                                """.formatted(eligibleJobId)))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/student/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].interviews.length()").value(1))
                .andExpect(jsonPath("$.data[0].interviews[0].round_name").value("Technical Round"));

        Number skillId = com.jayway.jsonpath.JsonPath.read(
                mockMvc.perform(get("/api/v1/student/profile")
                                .header("Authorization", "Bearer " + studentToken))
                        .andReturn().getResponse().getContentAsString(),
                "$.data.skills[0].skill_id");
        mockMvc.perform(delete("/api/v1/student/skills")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"skill_id": %d}
                                """.formatted(skillId.longValue())))
                .andExpect(status().isOk());
    }

    private void approveStudent(String email) {
        var user = users.findByEmailIgnoreCase(email).orElseThrow();
        jdbcTemplate.update(
                "update students set approval_status = ? where user_id = ?",
                ApprovalStatus.Approved.name(), user.getUserId());
    }

    private long insertJob(
            Long companyId, String title, String jobType, String location, String[] requiredSkills,
            java.math.BigDecimal minimumCgpa, Instant deadline, String status, java.math.BigDecimal salary) {
        org.springframework.jdbc.support.KeyHolder keyHolder =
                new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    insert into job_postings (
                        company_id, job_title, job_description, salary, job_type, location,
                        required_skills, min_cgpa, application_deadline, job_status
                    ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"job_id"});
            statement.setLong(1, companyId);
            statement.setString(2, title);
            statement.setString(3, title + " role");
            statement.setBigDecimal(4, salary);
            statement.setString(5, jobType);
            statement.setString(6, location);
            statement.setArray(7, connection.createArrayOf("VARCHAR", requiredSkills));
            statement.setBigDecimal(8, minimumCgpa);
            statement.setTimestamp(9, Timestamp.from(deadline));
            statement.setString(10, status);
            return statement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
}
