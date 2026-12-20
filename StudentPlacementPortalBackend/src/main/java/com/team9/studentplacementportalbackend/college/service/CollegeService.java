package com.team9.studentplacementportalbackend.college.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfile;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfile;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.Department;
import com.team9.studentplacementportalbackend.auth.dao.DepartmentRepository;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.college.dao.CollegeAnalyticsDao;
import com.team9.studentplacementportalbackend.college.dao.CollegeCompanyApproval;
import com.team9.studentplacementportalbackend.college.dao.CollegeCompanyApprovalRepository;
import com.team9.studentplacementportalbackend.college.dao.CollegeStudentDao;
import com.team9.studentplacementportalbackend.college.dto.CollegeAnalyticsResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeCompanyResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeProfileResponse;
import com.team9.studentplacementportalbackend.college.dto.CollegeStudentResponse;
import com.team9.studentplacementportalbackend.college.dto.DepartmentResponse;
import com.team9.studentplacementportalbackend.student.dao.StudentProfile;
import com.team9.studentplacementportalbackend.student.dao.PlacementStatus;
import com.team9.studentplacementportalbackend.student.dao.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CollegeService {
    private final CollegeProfileRepository colleges;
    private final UserAccountRepository users;
    private final DepartmentRepository departments;
    private final StudentProfileRepository students;
    private final CompanyProfileRepository companies;
    private final CollegeCompanyApprovalRepository approvals;
    private final CollegeStudentDao studentDao;
    private final CollegeAnalyticsDao analyticsDao;

    public CollegeService(
            CollegeProfileRepository colleges,
            UserAccountRepository users,
            DepartmentRepository departments,
            StudentProfileRepository students,
            CompanyProfileRepository companies,
            CollegeCompanyApprovalRepository approvals,
            CollegeStudentDao studentDao,
            CollegeAnalyticsDao analyticsDao) {
        this.colleges = colleges;
        this.users = users;
        this.departments = departments;
        this.students = students;
        this.companies = companies;
        this.approvals = approvals;
        this.studentDao = studentDao;
        this.analyticsDao = analyticsDao;
    }

    @Transactional(readOnly = true)
    public CollegeProfileResponse getProfile(Long collegeId) {
        CollegeProfile college = findCollege(collegeId);
        UserAccount user = users.findById(college.getUserId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "College account was not found"));
        return new CollegeProfileResponse(
                college.getCollegeId(), user.getEmail(), college.getCollegeName(), college.getPhoneNo(),
                college.getAddress(), college.getApprovalStatus());
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments(Long collegeId) {
        requireApprovedCollege(collegeId);
        return departments.findAllByCollegeIdOrderByDepartmentNameAsc(collegeId).stream()
                .map(this::toDepartmentResponse)
                .toList();
    }

    @Transactional
    public DepartmentResponse createDepartment(Long collegeId, String departmentName) {
        requireApprovedCollege(collegeId);
        String normalizedName = departmentName.trim();
        if (departments.existsByCollegeIdAndDepartmentNameIgnoreCase(collegeId, normalizedName)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_CONFLICT",
                    "A department with this name already exists");
        }
        return toDepartmentResponse(departments.save(new Department(collegeId, normalizedName)));
    }

    @Transactional
    public void deleteDepartment(Long collegeId, Long departmentId) {
        requireApprovedCollege(collegeId);
        Department department = departments.findById(departmentId)
                .filter(value -> value.getCollegeId().equals(collegeId))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Department was not found"));
        if (students.existsByDepartmentId(departmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_CONFLICT",
                    "A department with registered students cannot be deleted");
        }
        departments.delete(department);
    }

    @Transactional(readOnly = true)
    public List<CollegeCompanyResponse> listCompanies(Long collegeId) {
        requireApprovedCollege(collegeId);
        List<CollegeCompanyApproval> requests =
                approvals.findAllByCollegeIdOrderByReviewedAtDesc(collegeId);
        Map<Long, CompanyProfile> companyById = companies.findAllById(
                        requests.stream().map(CollegeCompanyApproval::getCompanyId).toList())
                .stream()
                .collect(Collectors.toMap(CompanyProfile::getCompanyId, Function.identity()));
        Map<Long, UserAccount> userById = users.findAllById(companyById.values().stream()
                        .map(CompanyProfile::getUserId).toList())
                .stream()
                .collect(Collectors.toMap(UserAccount::getUserId, Function.identity()));
        return requests.stream()
                .map(request -> toCompanyResponse(
                        request,
                        companyById.get(request.getCompanyId()),
                        userById))
                .toList();
    }

    @Transactional
    public CollegeCompanyResponse decideCompany(Long collegeId, Long companyId, String decision) {
        requireApprovedCollege(collegeId);
        ApprovalStatus status = parseDecision(decision);
        CollegeCompanyApproval request = approvals.findByCollegeIdAndCompanyId(collegeId, companyId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND",
                        "Company access request was not found for this college"));
        request.review(status);
        CompanyProfile company = companies.findById(companyId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Company was not found"));
        UserAccount user = users.findById(company.getUserId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Company account was not found"));
        return toCompanyResponse(request, company, Map.of(user.getUserId(), user));
    }

    @Transactional(readOnly = true)
    public List<CollegeStudentResponse> listStudents(
            Long collegeId, Long departmentId, String placementStatusValue) {
        requireApprovedCollege(collegeId);
        if (departmentId != null && !departments.existsByDeptIdAndCollegeId(departmentId, collegeId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ERR_NOT_FOUND",
                    "Department was not found for this college");
        }
        PlacementStatus placementStatus = parsePlacementStatus(placementStatusValue);
        return studentDao.findStudents(collegeId, departmentId, placementStatus);
    }

    @Transactional
    public void decideStudent(Long collegeId, Long studentId, String decision) {
        requireApprovedCollege(collegeId);
        ApprovalStatus status = parseDecision(decision);
        StudentProfile student = students.findById(studentId)
                .filter(value -> value.getCollegeId().equals(collegeId))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND",
                        "Student was not found for this college"));
        student.review(status);
    }

    @Transactional(readOnly = true)
    public CollegeAnalyticsResponse getAnalytics(Long collegeId) {
        requireApprovedCollege(collegeId);
        return analyticsDao.getAnalytics(collegeId);
    }

    private CollegeProfile requireApprovedCollege(Long collegeId) {
        CollegeProfile college = findCollege(collegeId);
        if (college.getApprovalStatus() != ApprovalStatus.Approved) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                    "College account must be approved before managing portal data");
        }
        return college;
    }

    private CollegeProfile findCollege(Long collegeId) {
        if (collegeId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                    "The authenticated token does not contain a college profile id");
        }
        return colleges.findById(collegeId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                        "A valid college profile is required"));
    }

    private DepartmentResponse toDepartmentResponse(Department department) {
        return new DepartmentResponse(
                department.getDeptId(), department.getCollegeId(), department.getDepartmentName());
    }

    private CollegeCompanyResponse toCompanyResponse(
            CollegeCompanyApproval approval,
            CompanyProfile company,
            Map<Long, UserAccount> userById) {
        UserAccount user = company == null ? null : userById.get(company.getUserId());
        return new CollegeCompanyResponse(
                approval.getCompanyId(),
                company == null ? null : company.getCompanyName(),
                user == null ? null : user.getEmail(),
                company == null ? null : company.getWebsite(),
                company == null ? null : company.getContactPerson(),
                company == null ? null : company.getContactPhone(),
                company == null ? null : company.getCompanyDescription(),
                approval.getStatus(),
                approval.getReviewedAt());
    }

    private ApprovalStatus parseDecision(String value) {
        try {
            return ApprovalStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "status must be Approved or Rejected");
        }
    }

    private PlacementStatus parsePlacementStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return PlacementStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "placement_status must be Placed or Unplaced");
        }
    }
}
