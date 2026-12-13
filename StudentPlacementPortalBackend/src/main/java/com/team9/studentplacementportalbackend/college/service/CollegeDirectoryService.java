package com.team9.studentplacementportalbackend.college.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.DepartmentRepository;
import com.team9.studentplacementportalbackend.college.dto.CollegeVerificationResponse;
import com.team9.studentplacementportalbackend.college.dto.DepartmentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CollegeDirectoryService {
    private final CollegeProfileRepository colleges;
    private final DepartmentRepository departments;

    public CollegeDirectoryService(
            CollegeProfileRepository colleges,
            DepartmentRepository departments) {
        this.colleges = colleges;
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    public CollegeVerificationResponse verifyCollege(Long collegeId) {
        var college = colleges.findById(collegeId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "College ID was not found"));
        List<DepartmentResponse> departmentList =
                departments.findAllByCollegeIdOrderByDepartmentNameAsc(collegeId).stream()
                        .map(department -> new DepartmentResponse(
                                department.getDeptId(),
                                department.getCollegeId(),
                                department.getDepartmentName()))
                        .toList();
        return new CollegeVerificationResponse(
                college.getCollegeId(),
                college.getCollegeName(),
                college.getApprovalStatus(),
                departmentList);
    }
}
