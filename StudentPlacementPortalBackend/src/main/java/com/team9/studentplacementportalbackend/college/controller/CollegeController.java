package com.team9.studentplacementportalbackend.college.controller;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.api.ApiResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeAnalyticsResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeCompanyResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeProfileResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeStudentResponse;
import com.team9.studentplacementportalbackend.college.dto.CompanyDecisionRequest;
import com.team9.studentplacementportalbackend.college.dto.CreateDepartmentRequest;
import com.team9.studentplacementportalbackend.college.dto.DeleteDepartmentRequest;
import com.team9.studentplacementportalbackend.college.dto.DepartmentResponse;
import com.team9.studentplacementportalbackend.college.dto.StudentDecisionRequest;
import com.team9.studentplacementportalbackend.college.service.CollegeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/college")
@PreAuthorize("hasRole('COLLEGE')")
public class CollegeController {
    private final CollegeService collegeService;

    public CollegeController(CollegeService collegeService) {
        this.collegeService = collegeService;
    }

    @GetMapping("/profile")
    public ApiResponse<CollegeProfileResponse> profile(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("College profile retrieved successfully",
                collegeService.getProfile(collegeId(jwt)));
    }

    @GetMapping("/departments")
    public ApiResponse<List<DepartmentResponse>> listDepartments(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Departments retrieved successfully",
                collegeService.listDepartments(collegeId(jwt)));
    }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DepartmentResponse> createDepartment(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateDepartmentRequest request) {
        return ApiResponse.success("Department created successfully",
                collegeService.createDepartment(collegeId(jwt), request.departmentName()));
    }

    @DeleteMapping("/departments")
    public ApiResponse<Map<String, Object>> deleteDepartment(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeleteDepartmentRequest request) {
        collegeService.deleteDepartment(collegeId(jwt), request.departmentId());
        return ApiResponse.success("Department deleted successfully",
                Map.of("dept_id", request.departmentId()));
    }

    @GetMapping("/companies")
    public ApiResponse<List<CollegeCompanyResponse>> listCompanies(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Company access requests retrieved successfully",
                collegeService.listCompanies(collegeId(jwt)));
    }

    @PutMapping("/companies/decision")
    public ApiResponse<CollegeCompanyResponse> decideCompany(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CompanyDecisionRequest request) {
        return ApiResponse.success("Company approval status updated",
                collegeService.decideCompany(
                        collegeId(jwt), request.companyId(), request.status()));
    }

    @GetMapping("/students")
    public ApiResponse<List<CollegeStudentResponse>> listStudents(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "dept_id", required = false) @Positive Long departmentId,
            @RequestParam(name = "placement_status", required = false) String placementStatus) {
        return ApiResponse.success("Students retrieved successfully",
                collegeService.listStudents(collegeId(jwt), departmentId, placementStatus));
    }

    @PutMapping("/students/decision")
    public ApiResponse<Map<String, Object>> decideStudent(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StudentDecisionRequest request) {
        collegeService.decideStudent(collegeId(jwt), request.studentId(), request.status());
        return ApiResponse.success("Student approval status updated", Map.of(
                "student_id", request.studentId(),
                "approval_status", request.status()));
    }

    @GetMapping("/analytics")
    public ApiResponse<CollegeAnalyticsResponse> analytics(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("College placement analytics retrieved successfully",
                collegeService.getAnalytics(collegeId(jwt)));
    }

    private Long collegeId(Jwt jwt) {
        Object profileId = jwt.getClaim("profile_id");
        if (profileId instanceof Number number) {
            return number.longValue();
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                "The authenticated token does not contain a college profile id");
    }
}
