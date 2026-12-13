package com.team9.studentplacementportalbackend.student.controller;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.api.ApiResponse;
import com.team9.studentplacementportalbackend.student.dto.ApplyToJobRequest;
import com.team9.studentplacementportalbackend.student.dto.DeleteStudentSkillRequest;
import com.team9.studentplacementportalbackend.student.dto.SkillGapRequest;
import com.team9.studentplacementportalbackend.student.dto.SkillGapResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentApplicationResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentJobFilters;
import com.team9.studentplacementportalbackend.student.dto.StudentJobResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentProfileRequest;
import com.team9.studentplacementportalbackend.student.dto.StudentProfileResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentResumeResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentSkillRequest;
import com.team9.studentplacementportalbackend.student.dto.StudentSkillResponse;
import com.team9.studentplacementportalbackend.student.service.StudentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/student")
@PreAuthorize("hasRole('STUDENT')")
@Validated
public class StudentController {
    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/profile")
    public ApiResponse<StudentProfileResponse> profile(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Student profile retrieved successfully",
                studentService.getProfile(studentId(jwt)));
    }

    @PutMapping("/profile")
    public ApiResponse<StudentProfileResponse> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StudentProfileRequest request) {
        return ApiResponse.success("Student profile updated successfully",
                studentService.updateProfile(studentId(jwt), request));
    }

    @PostMapping(value = "/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<StudentResumeResponse> uploadResume(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file) {
        return ApiResponse.success("Resume uploaded successfully",
                studentService.uploadResume(studentId(jwt), file));
    }

    @GetMapping("/resume/{resumeId}")
    public ResponseEntity<Resource> downloadResume(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID resumeId) {
        Path resume = studentService.getResume(studentId(jwt), resumeId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename("resume.pdf", StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(new FileSystemResource(resume));
    }

    @PostMapping("/skills")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StudentSkillResponse> addOrUpdateSkill(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StudentSkillRequest request) {
        return ApiResponse.success("Student skill saved successfully",
                studentService.addOrUpdateSkill(studentId(jwt), request));
    }

    @DeleteMapping("/skills")
    public ApiResponse<Map<String, Object>> deleteSkill(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeleteStudentSkillRequest request) {
        studentService.deleteSkill(studentId(jwt), request.skillId());
        return ApiResponse.success("Student skill deleted successfully",
                Map.of("skill_id", request.skillId()));
    }

    @GetMapping("/jobs")
    public ApiResponse<List<StudentJobResponse>> listJobs(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "job_type", required = false) String jobType,
            @RequestParam(required = false) @Size(max = 150) String location,
            @RequestParam(name = "min_salary", required = false) @DecimalMin("0.00") BigDecimal minimumSalary,
            @RequestParam(required = false) @Size(max = 200) String search) {
        return ApiResponse.success("Eligible job postings retrieved successfully",
                studentService.listJobs(
                        studentId(jwt), new StudentJobFilters(jobType, location, minimumSalary, search)));
    }

    @PostMapping("/jobs/skill-gap")
    public ApiResponse<SkillGapResponse> analyzeSkillGap(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SkillGapRequest request) {
        return ApiResponse.success("Skill gap analysis completed",
                studentService.analyzeSkillGap(studentId(jwt), request.jobId()));
    }

    @PostMapping("/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StudentApplicationResponse> applyToJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ApplyToJobRequest request) {
        return ApiResponse.success("Job application submitted successfully",
                studentService.applyToJob(studentId(jwt), request.jobId()));
    }

    @GetMapping("/applications")
    public ApiResponse<List<StudentApplicationResponse>> listApplications(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("Student applications retrieved successfully",
                studentService.listApplications(studentId(jwt)));
    }

    private Long studentId(Jwt jwt) {
        Object profileId = jwt.getClaim("profile_id");
        if (profileId instanceof Number number) {
            return number.longValue();
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                "The authenticated token does not contain a student profile id");
    }
}
