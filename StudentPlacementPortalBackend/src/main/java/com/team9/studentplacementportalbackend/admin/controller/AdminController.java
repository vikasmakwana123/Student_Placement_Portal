package com.team9.studentplacementportalbackend.admin.controller;

import com.team9.studentplacementportalbackend.admin.dto.AdminAnalyticsResponse;
import com.team9.studentplacementportalbackend.admin.dto.CollegeDecisionRequest;
import com.team9.studentplacementportalbackend.admin.dto.CollegeResponse;
import com.team9.studentplacementportalbackend.admin.dto.CreateCollegeRequest;
import com.team9.studentplacementportalbackend.admin.dto.DeleteCollegeRequest;
import com.team9.studentplacementportalbackend.admin.service.AdminService;
import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.api.ApiResponse;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/colleges")
    public ApiResponse<List<CollegeResponse>> listColleges(
            @RequestParam(name = "approval_status", required = false) String approvalStatus) {
        return ApiResponse.success("Colleges retrieved successfully",
                adminService.listColleges(approvalStatus));
    }

    @PostMapping("/colleges")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CollegeResponse> createCollege(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCollegeRequest request) {
        return ApiResponse.success("College created successfully",
                adminService.createCollege(request, adminId(jwt)));
    }

    @PutMapping("/colleges/decision")
    public ApiResponse<CollegeResponse> decideCollege(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CollegeDecisionRequest request) {
        return ApiResponse.success("College approval status updated",
                adminService.decideCollege(request.collegeId(), request.approvalStatus(), adminId(jwt)));
    }

    @DeleteMapping("/colleges")
    public ApiResponse<Map<String, Object>> deleteCollege(
            @Valid @RequestBody DeleteCollegeRequest request) {
        adminService.deleteCollege(request.collegeId());
        return ApiResponse.success("College deleted successfully",
                Map.of("college_id", request.collegeId()));
    }

    @GetMapping("/analytics")
    public ApiResponse<AdminAnalyticsResponse> analytics() {
        return ApiResponse.success("Platform analytics retrieved successfully", adminService.analytics());
    }

    private Long adminId(Jwt jwt) {
        Object profileId = jwt.getClaim("profile_id");
        if (profileId instanceof Number number) {
            return number.longValue();
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                "The authenticated token does not contain an admin profile id");
    }
}
