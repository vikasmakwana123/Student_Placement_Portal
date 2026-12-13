package com.team9.studentplacementportalbackend.student.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfile;
import com.team9.studentplacementportalbackend.auth.dao.CollegeProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.Department;
import com.team9.studentplacementportalbackend.auth.dao.DepartmentRepository;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import com.team9.studentplacementportalbackend.student.dao.SkillLevel;
import com.team9.studentplacementportalbackend.student.dao.StudentApplicationDao;
import com.team9.studentplacementportalbackend.student.dao.StudentJobDao;
import com.team9.studentplacementportalbackend.student.dao.StudentProfile;
import com.team9.studentplacementportalbackend.student.dao.StudentProfileRepository;
import com.team9.studentplacementportalbackend.student.dao.StudentSkill;
import com.team9.studentplacementportalbackend.student.dao.StudentSkillRepository;
import com.team9.studentplacementportalbackend.student.dto.ApplyToJobRequest;
import com.team9.studentplacementportalbackend.student.dto.SkillGapResponse;
import com.team9.studentplacementportalbackend.student.dto.SkillMatchResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentApplicationResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentJobFilters;
import com.team9.studentplacementportalbackend.student.dto.StudentJobResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentProfileRequest;
import com.team9.studentplacementportalbackend.student.dto.StudentProfileResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentResumeResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentSkillRequest;
import com.team9.studentplacementportalbackend.student.dto.StudentSkillResponse;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StudentService {
    private static final long MAX_RESUME_SIZE = 2L * 1024 * 1024;
    private static final Set<String> JOB_TYPES = Set.of("Internship", "Full-time", "PPO", "Part-time");

    private final StudentProfileRepository students;
    private final StudentSkillRepository skills;
    private final UserAccountRepository users;
    private final CollegeProfileRepository colleges;
    private final DepartmentRepository departments;
    private final StudentJobDao jobs;
    private final StudentApplicationDao applications;
    private final ResumeStorageService resumeStorage;

    public StudentService(
            StudentProfileRepository students,
            StudentSkillRepository skills,
            UserAccountRepository users,
            CollegeProfileRepository colleges,
            DepartmentRepository departments,
            StudentJobDao jobs,
            StudentApplicationDao applications,
            ResumeStorageService resumeStorage) {
        this.students = students;
        this.skills = skills;
        this.users = users;
        this.colleges = colleges;
        this.departments = departments;
        this.jobs = jobs;
        this.applications = applications;
        this.resumeStorage = resumeStorage;
    }

    @Transactional
    public StudentProfileResponse getProfile(Long studentId) {
        return toProfileResponse(requireStudent(studentId));
    }

    @Transactional
    public StudentProfileResponse updateProfile(Long studentId, StudentProfileRequest request) {
        StudentProfile student = requireStudent(studentId);
        student.updateProfile(
                request.studentName().trim(),
                trimIfPresent(request.phoneNo()),
                trimIfPresent(request.address()),
                request.graduationYear(),
                request.cgpa(),
                trimIfPresent(request.linkedinUrl()),
                trimIfPresent(request.githubUrl()));
        students.save(student);
        return toProfileResponse(student);
    }

    @Transactional
    public StudentResumeResponse uploadResume(Long studentId, MultipartFile file) {
        validateResume(file);
        UUID fileId;
        try {
            fileId = resumeStorage.store(file);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "The uploaded file is not a valid PDF");
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ERR_STORAGE",
                    "The resume could not be stored");
        }

        String resumeUrl = "/api/v1/student/resume/" + fileId;
        StudentProfile student = requireStudent(studentId);
        student.setResumeUrl(resumeUrl);
        students.save(student);
        return new StudentResumeResponse(resumeUrl);
    }

    @Transactional
    public Path getResume(Long studentId, UUID resumeId) {
        StudentProfile student = requireStudent(studentId);
        String expectedUrl = "/api/v1/student/resume/" + resumeId;
        if (!expectedUrl.equals(student.getResumeUrl())
                && !applications.hasResumeSnapshot(student.getStudentId(), expectedUrl)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Resume was not found");
        }
        try {
            return resumeStorage.find(resumeId);
        } catch (NoSuchFileException exception) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Resume was not found");
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ERR_STORAGE",
                    "The resume could not be read");
        }
    }

    @Transactional
    public StudentSkillResponse addOrUpdateSkill(Long studentId, StudentSkillRequest request) {
        StudentProfile student = requireStudent(studentId);
        String skillName = request.skillName().trim();
        StudentSkill skill = skills.findByStudentIdAndSkillNameIgnoreCase(
                        student.getStudentId(), skillName)
                .orElseGet(() -> new StudentSkill(
                        student.getStudentId(), skillName, request.proficiencyLevel()));
        skill.setProficiencyLevel(request.proficiencyLevel());
        return toSkillResponse(skills.save(skill));
    }

    @Transactional
    public void deleteSkill(Long studentId, Long skillId) {
        StudentProfile student = requireStudent(studentId);
        StudentSkill skill = skills.findBySkillIdAndStudentId(skillId, student.getStudentId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Skill was not found"));
        skills.delete(skill);
    }

    @Transactional
    public List<StudentJobResponse> listJobs(Long studentId, StudentJobFilters filters) {
        StudentProfile student = requireStudent(studentId);
        validateJobType(filters.jobType());
        StudentJobFilters normalizedFilters = new StudentJobFilters(
                normalizeOptional(filters.jobType()),
                normalizeOptional(filters.location()),
                filters.minimumSalary(),
                normalizeOptional(filters.search()));
        return jobs.findVisibleJobs(student.getCollegeId(), student.getCgpa(), normalizedFilters);
    }

    @Transactional
    public SkillGapResponse analyzeSkillGap(Long studentId, Long jobId) {
        StudentProfile student = requireStudent(studentId);
        StudentJobResponse job = jobs.findVisibleJob(student.getCollegeId(), jobId, student.getCgpa())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Job was not found or is not available"));
        Map<String, StudentSkill> studentSkills = skills.findAllByStudentIdOrderBySkillNameAsc(
                        student.getStudentId())
                .stream()
                .collect(Collectors.toMap(
                        skill -> skill.getSkillName().toLowerCase(Locale.ROOT),
                        skill -> skill,
                        (first, ignored) -> first));
        Map<String, String> uniqueRequiredSkills = new LinkedHashMap<>();
        for (String requiredSkill : job.requiredSkills()) {
            uniqueRequiredSkills.putIfAbsent(
                    requiredSkill.toLowerCase(Locale.ROOT), requiredSkill);
        }

        List<SkillMatchResponse> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> requiredSkill : uniqueRequiredSkills.entrySet()) {
            StudentSkill studentSkill = studentSkills.get(requiredSkill.getKey());
            if (studentSkill == null) {
                missing.add(requiredSkill.getValue());
            } else {
                matched.add(new SkillMatchResponse(
                        studentSkill.getSkillName(), studentSkill.getProficiencyLevel()));
            }
        }
        double matchPercentage = uniqueRequiredSkills.isEmpty() ? 100.0
                : BigDecimal.valueOf(matched.size() * 100.0 / uniqueRequiredSkills.size())
                        .setScale(1, RoundingMode.HALF_UP)
                        .doubleValue();
        return new SkillGapResponse(job.jobId(), matchPercentage, matched, missing);
    }

    @Transactional
    public StudentApplicationResponse applyToJob(Long studentId, Long jobId) {
        StudentProfile student = requireStudent(studentId);
        StudentJobResponse job = jobs.findVisibleJob(student.getCollegeId(), jobId, student.getCgpa())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Job was not found or is not available"));
        if (job.applicationDeadline() == null || !job.applicationDeadline().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_JOB_CLOSED",
                    "The application deadline for this job has passed");
        }
        if (!job.eligible()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_NOT_ELIGIBLE",
                    "Your CGPA does not meet the minimum requirement for this job");
        }
        if (applications.existsForStudentAndJob(student.getStudentId(), jobId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_DUPLICATE_APPLICATION",
                    "You have already applied to this job");
        }
        return applications.createApplication(
                student.getStudentId(), jobId, student.getResumeUrl());
    }

    @Transactional
    public List<StudentApplicationResponse> listApplications(Long studentId) {
        StudentProfile student = requireStudent(studentId);
        return applications.listByStudentId(student.getStudentId());
    }

    private StudentProfile requireStudent(Long studentId) {
        if (studentId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_FORBIDDEN",
                    "The authenticated token does not contain a student profile id");
        }
        return students.findById(studentId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN, "ERR_FORBIDDEN", "A valid student profile is required"));
    }

    private StudentProfileResponse toProfileResponse(StudentProfile student) {
        UserAccount user = users.findById(student.getUserId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Student account was not found"));
        CollegeProfile college = colleges.findById(student.getCollegeId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Student college was not found"));
        Department department = departments.findById(student.getDepartmentId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", "Student department was not found"));
        List<StudentSkillResponse> studentSkills =
                skills.findAllByStudentIdOrderBySkillNameAsc(student.getStudentId()).stream()
                        .map(this::toSkillResponse)
                        .toList();
        return new StudentProfileResponse(
                student.getStudentId(),
                user.getEmail(),
                student.getStudentName(),
                student.getPhoneNo(),
                student.getAddress(),
                student.getGraduationYear(),
                student.getCgpa(),
                student.getResumeUrl(),
                student.getLinkedinUrl(),
                student.getGithubUrl(),
                student.getPlacementStatus(),
                college.getCollegeId(),
                college.getCollegeName(),
                department.getDeptId(),
                department.getDepartmentName(),
                studentSkills);
    }

    private StudentSkillResponse toSkillResponse(StudentSkill skill) {
        return new StudentSkillResponse(
                skill.getSkillId(), skill.getSkillName(), skill.getProficiencyLevel());
    }

    private void validateResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION", "A PDF file is required");
        }
        if (file.getSize() > MAX_RESUME_SIZE) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "ERR_FILE_TOO_LARGE",
                    "Resume files must not exceed 2 MB");
        }
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "Only PDF resumes are allowed");
        }
    }

    private void validateJobType(String jobType) {
        if (jobType != null && !jobType.isBlank() && !JOB_TYPES.contains(jobType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "job_type must be Internship, Full-time, PPO, or Part-time");
        }
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String trimIfPresent(String value) {
        return value == null ? null : value.trim();
    }
}
