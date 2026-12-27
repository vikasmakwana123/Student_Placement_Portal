package com.team9.studentplacementportalbackend.college.controller;

import com.team9.studentplacementportalbackend.api.ApiResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeVerificationResponse;
import com.team9.studentplacementportalbackend.college.service.CollegeDirectoryService;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/colleges")
@Validated
public class CollegeDirectoryController {
    private final CollegeDirectoryService collegeDirectoryService;

    public CollegeDirectoryController(CollegeDirectoryService collegeDirectoryService) {
        this.collegeDirectoryService = collegeDirectoryService;
    }

    @GetMapping("/verify")
    @PreAuthorize("permitAll()")
    public ApiResponse<CollegeVerificationResponse> verifyCollege(
            @RequestParam(name = "college_id") @Positive Long collegeId) {
        return ApiResponse.success("College verified successfully",
                collegeDirectoryService.verifyCollege(collegeId));
    }
}
