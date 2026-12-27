package com.team9.studentplacementportalbackend.company.controller;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.api.ApiResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyApplicantResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyCollegeRequest;
import com.team9.studentplacementportalbackend.company.dto.CompanyCollegeResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyJobIdRequest;
import com.team9.studentplacementportalbackend.company.dto.CompanyJobResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyProfileRequest;
import com.team9.studentplacementportalbackend.company.dto.CompanyProfileResponse;
import com.team9.studentplacementportalbackend.company.dto.CreateCompanyInterviewRequest;
import com.team9.studentplacementportalbackend.company.dto.CreateCompanyJobRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateApplicationStatusRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateCompanyInterviewRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateCompanyJobRequest;
import com.team9.studentplacementportalbackend.company.dto.VisibilityCollegeResponse;
import com.team9.studentplacementportalbackend.company.service.CompanyService;
import com.team9.studentplacementportalbackend.student.dto.StudentInterviewResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/company")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyController {
    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping("/profile")
    public ApiResponse<CompanyProfileResponse> profile(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Company profile retrieved successfully",
                companyService.getProfile(companyId(jwt)));
    }

    @PutMapping("/profile")
    public ApiResponse<CompanyProfileResponse> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CompanyProfileRequest request) {
        return ApiResponse.success("Company profile updated successfully",
                companyService.updateProfile(companyId(jwt), request));
    }

    @PostMapping("/college-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CompanyCollegeResponse> requestCollegeAccess(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CompanyCollegeRequest request) {
        return ApiResponse.success("College access requested successfully",
                companyService.requestCollegeAccess(companyId(jwt), request));
    }

    @GetMapping("/college-requests")
    public ApiResponse<List<CompanyCollegeResponse>> collegeRequests(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("College access requests retrieved successfully",
                companyService.listCollegeRequests(companyId(jwt)));
    }

    @GetMapping("/job-visibility/colleges")
    public ApiResponse<List<VisibilityCollegeResponse>> visibilityColleges(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Colleges retrieved successfully",
                companyService.listVisibilityColleges(companyId(jwt)));
    }

    @GetMapping("/jobs")
    public ApiResponse<List<CompanyJobResponse>> jobs(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Company job postings retrieved successfully",
                companyService.listJobs(companyId(jwt)));
    }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CompanyJobResponse> createJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCompanyJobRequest request) {
        return ApiResponse.success("Job posting created successfully",
                companyService.createJob(companyId(jwt), request));
    }

    @PutMapping("/jobs")
    public ApiResponse<CompanyJobResponse> updateJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateCompanyJobRequest request) {
        return ApiResponse.success("Job posting updated successfully",
                companyService.updateJob(companyId(jwt), request));
    }

    @DeleteMapping("/jobs")
    public ApiResponse<Map<String, Object>> closeJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CompanyJobIdRequest request) {
        companyService.closeJob(companyId(jwt), request.jobId());
        return ApiResponse.success("Job posting closed successfully",
                Map.of("job_id", request.jobId(), "job_status", "Closed"));
    }

    @PostMapping("/jobs/applicants")
    public ApiResponse<List<CompanyApplicantResponse>> applicants(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CompanyJobIdRequest request) {
        return ApiResponse.success("Job applicants retrieved successfully",
                companyService.listApplicants(companyId(jwt), request.jobId()));
    }

    @PutMapping("/applications/status")
    public ApiResponse<CompanyApplicantResponse> updateApplicationStatus(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return ApiResponse.success("Application status updated successfully",
                companyService.updateApplicationStatus(companyId(jwt), request));
    }

    @PostMapping("/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StudentInterviewResponse> createInterview(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCompanyInterviewRequest request) {
        return ApiResponse.success("Interview scheduled successfully",
                companyService.createInterview(companyId(jwt), request));
    }

    @PutMapping("/interviews")
    public ApiResponse<StudentInterviewResponse> updateInterview(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateCompanyInterviewRequest request) {
        return ApiResponse.success("Interview updated successfully",
                companyService.updateInterview(companyId(jwt), request));
    }

    @GetMapping("/applications/{applicationId}/resume")
    public ResponseEntity<byte[]> applicantResume(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long applicationId) {
        byte[] resume = companyService.getApplicantResume(companyId(jwt), applicationId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("applicant-resume.pdf", StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(resume);
    }

    private Long companyId(Jwt jwt) {
        Object profileId = jwt.getClaim("profile_id");
        if (profileId instanceof Number number) {
            return number.longValue();
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                "The authenticated token does not contain a company profile id");
    }
}
