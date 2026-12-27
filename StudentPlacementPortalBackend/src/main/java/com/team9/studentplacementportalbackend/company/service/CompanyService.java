package com.team9.studentplacementportalbackend.company.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfile;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfile;
import com.team9.studentplacementportalbackend.auth.dao.CompanyProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.college.dao.CollegeCompanyApproval;
import com.team9.studentplacementportalbackend.college.dao.CollegeCompanyApprovalRepository;
import com.team9.studentplacementportalbackend.company.dao.CompanyDao;
import com.team9.studentplacementportalbackend.company.dto.CompanyApplicantResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyCollegeRequest;
import com.team9.studentplacementportalbackend.company.dto.CompanyCollegeResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyJobResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyProfileRequest;
import com.team9.studentplacementportalbackend.company.dto.CompanyProfileResponse;
import com.team9.studentplacementportalbackend.company.dto.CreateCompanyInterviewRequest;
import com.team9.studentplacementportalbackend.company.dto.CreateCompanyJobRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateApplicationStatusRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateCompanyInterviewRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateCompanyJobRequest;
import com.team9.studentplacementportalbackend.company.dto.VisibilityCollegeResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentInterviewResponse;
import com.team9.studentplacementportalbackend.student.service.ResumeStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class CompanyService {
    private static final Pattern RESUME_URL =
            Pattern.compile("^/api/v1/student/resume/([0-9a-fA-F-]{36})$");

    private final CompanyProfileRepository companies;
    private final CollegeProfileRepository colleges;
    private final UserAccountRepository users;
    private final CollegeCompanyApprovalRepository approvals;
    private final CompanyDao companyDao;
    private final ResumeStorageService resumeStorage;

    public CompanyService(
            CompanyProfileRepository companies,
            CollegeProfileRepository colleges,
            UserAccountRepository users,
            CollegeCompanyApprovalRepository approvals,
            CompanyDao companyDao,
            ResumeStorageService resumeStorage) {
        this.companies = companies;
        this.colleges = colleges;
        this.users = users;
        this.approvals = approvals;
        this.companyDao = companyDao;
        this.resumeStorage = resumeStorage;
    }

    @Transactional(readOnly = true)
    public CompanyProfileResponse getProfile(Long companyId) {
        CompanyProfile company = requireCompany(companyId);
        UserAccount user = users.findById(company.getUserId())
                .orElseThrow(() -> notFound("Company account was not found"));
        return toProfileResponse(company, user);
    }

    @Transactional
    public CompanyProfileResponse updateProfile(Long companyId, CompanyProfileRequest request) {
        CompanyProfile company = requireCompany(companyId);
        company.updateProfile(
                request.companyName().trim(),
                trimIfPresent(request.website()),
                trimIfPresent(request.contactPerson()),
                trimIfPresent(request.contactPhone()),
                trimIfPresent(request.companyDescription()));
        companies.save(company);
        UserAccount user = users.findById(company.getUserId())
                .orElseThrow(() -> notFound("Company account was not found"));
        return toProfileResponse(company, user);
    }

    @Transactional
    public CompanyCollegeResponse requestCollegeAccess(Long companyId, CompanyCollegeRequest request) {
        CollegeProfile college = colleges.findById(request.collegeId())
                .orElseThrow(() -> notFound("College was not found"));
        if (college.getApprovalStatus() != ApprovalStatus.Approved) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_COLLEGE_NOT_APPROVED",
                    "Access can only be requested from an approved college");
        }
        CollegeCompanyApproval approval = approvals
                .findByCollegeIdAndCompanyId(college.getCollegeId(), companyId)
                .orElse(null);
        if (approval != null) {
            if (approval.getStatus() != ApprovalStatus.Rejected) {
                throw new ApiException(HttpStatus.CONFLICT, "ERR_CONFLICT",
                        "A request already exists for this college");
            }
            approval.review(ApprovalStatus.Pending);
        } else {
            approval = new CollegeCompanyApproval(college.getCollegeId(), companyId);
        }
        approvals.save(approval);
        return toCollegeResponse(approval, college);
    }

    @Transactional(readOnly = true)
    public List<CompanyCollegeResponse> listCollegeRequests(Long companyId) {
        List<CollegeCompanyApproval> requests =
                approvals.findAllByCompanyIdOrderByReviewedAtDesc(companyId);
        Map<Long, CollegeProfile> collegesById = colleges.findAllById(
                        requests.stream().map(CollegeCompanyApproval::getCollegeId).toList())
                .stream()
                .collect(Collectors.toMap(CollegeProfile::getCollegeId, Function.identity()));
        return requests.stream()
                .map(request -> toCollegeResponse(request, collegesById.get(request.getCollegeId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CompanyJobResponse> listJobs(Long companyId) {
        requireCompany(companyId);
        return companyDao.listJobs(companyId);
    }

    @Transactional
    public CompanyJobResponse createJob(Long companyId, CreateCompanyJobRequest request) {
        requireCompany(companyId);
        // If the client sends no mode, behave like before: all colleges.
        String scope = request.visibilityScope() == null ? "ALL_COLLEGES" : request.visibilityScope();
        List<Long> collegeIds = checkColleges(companyId, scope, request.collegeIds());
        CompanyJobResponse job = companyDao.createJob(companyId, request);
        companyDao.saveVisibility(job.jobId(), scope, collegeIds);
        return companyDao.findJob(companyId, job.jobId()).orElseThrow();
    }

    @Transactional
    public CompanyJobResponse updateJob(Long companyId, UpdateCompanyJobRequest request) {
        requireCompany(companyId);
        CompanyJobResponse current = companyDao.findJob(companyId, request.jobId())
                .orElseThrow(() -> notFound("Job posting was not found"));
        if (request.jobTitle() != null && request.jobTitle().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "job_title cannot be blank");
        }
        if (request.jobDescription() != null && request.jobDescription().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "job_description cannot be blank");
        }
        String finalStatus = request.jobStatus() == null ? current.jobStatus() : request.jobStatus();
        if ("Open".equals(finalStatus)
                && request.applicationDeadline() != null
                && !request.applicationDeadline().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "application_deadline must be in the future");
        }
        if (request.visibilityScope() == null && request.collegeIds() != null) {
            throw invalid("visibility_scope is required when college_ids is sent");
        }
        // findJob above already proved that this job belongs to this company.
        if (request.visibilityScope() != null) {
            List<Long> collegeIds = checkColleges(companyId, request.visibilityScope(), request.collegeIds());
            companyDao.saveVisibility(request.jobId(), request.visibilityScope(), collegeIds);
        }
        return companyDao.updateJob(companyId, request);
    }

    @Transactional(readOnly = true)
    public List<VisibilityCollegeResponse> listVisibilityColleges(Long companyId) {
        requireCompany(companyId);
        return companyDao.listVisibilityColleges(companyId);
    }

    // Returns a safe list of IDs, or throws a 400 error.
    private List<Long> checkColleges(Long companyId, String scope, List<Long> collegeIds) {
        List<Long> ids = collegeIds == null ? List.of() : collegeIds;
        if (scope.equals("ALL_COLLEGES")) {
            if (!ids.isEmpty()) throw invalid("college_ids must be empty for ALL_COLLEGES");
            return ids;
        }
        if (ids.isEmpty()) throw invalid("Select at least one college");
        if (new HashSet<>(ids).size() != ids.size()) throw invalid("college_ids has duplicates");
        Set<Long> allowed = companyDao.listVisibilityColleges(companyId).stream()
                .map(VisibilityCollegeResponse::collegeId)
                .collect(Collectors.toSet());
        if (!allowed.containsAll(ids)) throw invalid("A selected college does not exist or is not approved");
        return ids;
    }

    private ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION", message);
    }

    @Transactional
    public void closeJob(Long companyId, Long jobId) {
        requireCompany(companyId);
        companyDao.closeJob(companyId, jobId);
    }

    @Transactional(readOnly = true)
    public List<CompanyApplicantResponse> listApplicants(Long companyId, Long jobId) {
        requireCompany(companyId);
        return companyDao.listApplicants(companyId, jobId);
    }

    @Transactional
    public CompanyApplicantResponse updateApplicationStatus(
            Long companyId, UpdateApplicationStatusRequest request) {
        requireCompany(companyId);
        return companyDao.updateApplicationStatus(companyId, request);
    }

    @Transactional
    public StudentInterviewResponse createInterview(
            Long companyId, CreateCompanyInterviewRequest request) {
        requireCompany(companyId);
        return companyDao.createInterview(companyId, request);
    }

    @Transactional
    public StudentInterviewResponse updateInterview(
            Long companyId, UpdateCompanyInterviewRequest request) {
        requireCompany(companyId);
        return companyDao.updateInterview(companyId, request);
    }

    @Transactional(readOnly = true)
    public byte[] getApplicantResume(Long companyId, Long applicationId) {
        requireCompany(companyId);
        String resumeUrl = companyDao.findSubmittedResumeUrl(companyId, applicationId);
        if (resumeUrl == null) {
            throw notFound("Resume was not found for this application");
        }
        Matcher matcher = RESUME_URL.matcher(resumeUrl);
        if (!matcher.matches()) {
            throw notFound("Resume was not found for this application");
        }
        try {
            return resumeStorage.find(UUID.fromString(matcher.group(1)));
        } catch (NoSuchFileException exception) {
            throw notFound("Resume file was not found");
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ERR_STORAGE",
                    "The resume could not be read");
        }
    }

    private CompanyProfile requireCompany(Long companyId) {
        if (companyId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                    "The authenticated token does not contain a company profile id");
        }
        return companies.findById(companyId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN, "ERR_FORBIDDEN", "A valid company profile is required"));
    }

    private CompanyProfileResponse toProfileResponse(CompanyProfile company, UserAccount user) {
        return new CompanyProfileResponse(
                company.getCompanyId(),
                user.getEmail(),
                company.getCompanyName(),
                company.getWebsite(),
                company.getContactPerson(),
                company.getContactPhone(),
                company.getCompanyDescription());
    }

    private CompanyCollegeResponse toCollegeResponse(
            CollegeCompanyApproval approval, CollegeProfile college) {
        return new CompanyCollegeResponse(
                approval.getCollegeId(),
                college == null ? null : college.getCollegeName(),
                approval.getStatus(),
                approval.getReviewedAt());
    }

    private String trimIfPresent(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", message);
    }
}
