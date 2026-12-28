package com.team9.studentplacementportalbackend.company.dao;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.company.dto.CompanyApplicantResponse;
import com.team9.studentplacementportalbackend.company.dto.CompanyJobResponse;
import com.team9.studentplacementportalbackend.company.dto.CreateCompanyInterviewRequest;
import com.team9.studentplacementportalbackend.company.dto.CreateCompanyJobRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateApplicationStatusRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateCompanyInterviewRequest;
import com.team9.studentplacementportalbackend.company.dto.UpdateCompanyJobRequest;
import com.team9.studentplacementportalbackend.company.dto.VisibilityCollegeResponse;
import com.team9.studentplacementportalbackend.student.dao.SkillLevel;
import com.team9.studentplacementportalbackend.student.dto.StudentInterviewResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentSkillResponse;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CompanyDao {
    private final JdbcTemplate jdbcTemplate;

    public CompanyDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CompanyJobResponse> listJobs(Long companyId) {
        List<CompanyJobResponse> jobs = jdbcTemplate.query("""
                select j.job_id, j.job_title, j.job_description, j.salary, j.job_type,
                       j.location, j.required_skills, j.min_cgpa, j.application_deadline,
                       j.job_status, j.visibility_scope,
                       (select count(*) from applications a where a.job_id = j.job_id) as application_count
                from job_postings j
                where j.company_id = ?
                order by j.created_at desc, j.job_id desc
                """, this::mapJob, companyId);
        return addColleges(companyId, jobs);
    }

    public Optional<CompanyJobResponse> findJob(Long companyId, Long jobId) {
        List<CompanyJobResponse> jobs = jdbcTemplate.query("""
                select j.job_id, j.job_title, j.job_description, j.salary, j.job_type,
                       j.location, j.required_skills, j.min_cgpa, j.application_deadline,
                       j.job_status, j.visibility_scope,
                       (select count(*) from applications a where a.job_id = j.job_id) as application_count
                from job_postings j
                where j.company_id = ? and j.job_id = ?
                """, this::mapJob, companyId, jobId);
        return addColleges(companyId, jobs).stream().findFirst();
    }

    public CompanyJobResponse createJob(Long companyId, CreateCompanyJobRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    insert into job_postings (
                        company_id, job_title, job_description, salary, job_type, location,
                        required_skills, min_cgpa, application_deadline, job_status
                    ) values (?, ?, ?, ?, cast(? as job_type), ?, ?, ?, ?, cast('Open' as job_status))
                    """, new String[]{"job_id"});
            statement.setLong(1, companyId);
            statement.setString(2, request.jobTitle().trim());
            statement.setString(3, request.jobDescription().trim());
            statement.setBigDecimal(4, request.salary());
            statement.setString(5, request.jobType());
            statement.setString(6, trimIfPresent(request.location()));
            statement.setArray(7, createSkillsArray(
                    connection, request.requiredSkills() == null ? List.of() : request.requiredSkills()));
            statement.setBigDecimal(8, request.minimumCgpa() == null
                    ? BigDecimal.ZERO : request.minimumCgpa());
            statement.setTimestamp(9, Timestamp.from(request.applicationDeadline()));
            return statement;
        }, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return the job id");
        }
        return findJob(companyId, generatedId.longValue())
                .orElseThrow(() -> new IllegalStateException("The created job posting was not found"));
    }

    public CompanyJobResponse updateJob(Long companyId, UpdateCompanyJobRequest request) {
        CompanyJobResponse current = findJob(companyId, request.jobId())
                .orElseThrow(() -> notFound("Job posting was not found"));
        String title = request.jobTitle() == null ? current.jobTitle() : request.jobTitle().trim();
        String description = request.jobDescription() == null
                ? current.jobDescription() : request.jobDescription().trim();
        BigDecimal salary = request.salary() == null ? current.salary() : request.salary();
        String jobType = request.jobType() == null ? current.jobType() : request.jobType();
        String location = request.location() == null ? current.location() : trimIfPresent(request.location());
        List<String> skills = request.requiredSkills() == null
                ? current.requiredSkills() : request.requiredSkills();
        BigDecimal minimumCgpa = request.minimumCgpa() == null
                ? current.minimumCgpa() : request.minimumCgpa();
        Instant deadline = request.applicationDeadline() == null
                ? current.applicationDeadline() : request.applicationDeadline();
        String status = request.jobStatus() == null ? current.jobStatus() : request.jobStatus();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    update job_postings
                    set job_title = ?, job_description = ?, salary = ?,
                        job_type = cast(? as job_type), location = ?, required_skills = ?,
                        min_cgpa = ?, application_deadline = ?, job_status = cast(? as job_status)
                    where company_id = ? and job_id = ?
                    """);
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setBigDecimal(3, salary);
            statement.setString(4, jobType);
            statement.setString(5, location);
            statement.setArray(6, createSkillsArray(connection, skills));
            statement.setBigDecimal(7, minimumCgpa);
            statement.setTimestamp(8, Timestamp.from(deadline));
            statement.setString(9, status);
            statement.setLong(10, companyId);
            statement.setLong(11, request.jobId());
            return statement;
        });
        return findJob(companyId, request.jobId())
                .orElseThrow(() -> notFound("Job posting was not found"));
    }

    // All approved colleges, plus this company's access status for each one.
    public List<VisibilityCollegeResponse> listVisibilityColleges(Long companyId) {
        return jdbcTemplate.query("""
                select c.college_id, c.college_name, ca.status
                from colleges c
                left join college_company_approvals ca
                  on ca.college_id = c.college_id and ca.company_id = ?
                where c.approval_status = 'Approved'
                order by c.college_name
                """, (rs, rowNum) -> new VisibilityCollegeResponse(
                rs.getLong("college_id"),
                rs.getString("college_name"),
                rs.getString("status") == null ? "Not requested" : rs.getString("status")), companyId);
    }

    // Replaces the job's college list. The service runs this inside a transaction.
    public void saveVisibility(Long jobId, String scope, List<Long> collegeIds) {
        jdbcTemplate.update("update job_postings set visibility_scope = ? where job_id = ?", scope, jobId);
        jdbcTemplate.update("delete from job_visibility_colleges where job_id = ?", jobId);
        for (Long collegeId : collegeIds) {
            jdbcTemplate.update(
                    "insert into job_visibility_colleges (job_id, college_id) values (?, ?)",
                    jobId, collegeId);
        }
    }

    // One query for all of the company's jobs, so we don't query once per job.
    private List<CompanyJobResponse> addColleges(Long companyId, List<CompanyJobResponse> jobs) {
        Map<Long, List<Long>> ids = new HashMap<>();
        Map<Long, List<String>> names = new HashMap<>();
        jdbcTemplate.query("""
                select v.job_id, c.college_id, c.college_name
                from job_visibility_colleges v
                join job_postings j on j.job_id = v.job_id
                join colleges c on c.college_id = v.college_id
                where j.company_id = ?
                order by c.college_name
                """, rs -> {
            long jobId = rs.getLong("job_id");
            ids.computeIfAbsent(jobId, key -> new ArrayList<>()).add(rs.getLong("college_id"));
            names.computeIfAbsent(jobId, key -> new ArrayList<>()).add(rs.getString("college_name"));
        }, companyId);
        return jobs.stream().map(job -> new CompanyJobResponse(
                job.jobId(), job.jobTitle(), job.jobDescription(), job.salary(), job.jobType(),
                job.location(), job.requiredSkills(), job.minimumCgpa(), job.applicationDeadline(),
                job.jobStatus(), job.applicationCount(), job.visibilityScope(),
                ids.getOrDefault(job.jobId(), List.of()),
                names.getOrDefault(job.jobId(), List.of()))).toList();
    }

    public void closeJob(Long companyId, Long jobId) {
        int updated = jdbcTemplate.update(
                "update job_postings set job_status = cast('Closed' as job_status) "
                        + "where company_id = ? and job_id = ?",
                companyId, jobId);
        if (updated == 0) throw notFound("Job posting was not found");
    }

    public List<CompanyApplicantResponse> listApplicants(Long companyId, Long jobId) {
        findJob(companyId, jobId).orElseThrow(() -> notFound("Job posting was not found"));
        List<ApplicantRow> rows = jdbcTemplate.query("""
                select a.app_id, s.student_id, s.student_name, u.email, s.phone_no,
                       d.department_name, s.cgpa, a.application_status,
                       a.submitted_resume_url, a.applied_at
                from applications a
                join job_postings j on j.job_id = a.job_id
                join students s on s.student_id = a.student_id
                join users u on u.user_id = s.user_id
                left join departments d on d.dept_id = s.dept_id
                where j.company_id = ? and j.job_id = ?
                order by a.applied_at desc, a.app_id desc
                """, (rs, rowNum) -> new ApplicantRow(
                rs.getLong("app_id"),
                rs.getLong("student_id"),
                rs.getString("student_name"),
                rs.getString("email"),
                rs.getString("phone_no"),
                rs.getString("department_name"),
                rs.getBigDecimal("cgpa"),
                rs.getString("application_status"),
                rs.getString("submitted_resume_url"),
                instant(rs, "applied_at")), companyId, jobId);
        return toApplicantResponses(rows);
    }

    public CompanyApplicantResponse updateApplicationStatus(
            Long companyId, UpdateApplicationStatusRequest request) {
        Long studentId = findStudentIdForApplication(companyId, request.applicationId());
        jdbcTemplate.update("""
                update applications
                set application_status = cast(? as application_status), updated_at = current_timestamp
                where app_id = ?
                """, request.applicationStatus(), request.applicationId());
        if ("Offered".equals(request.applicationStatus())) {
            jdbcTemplate.update("""
                    update students set placement_status = cast('Placed' as placement_status)
                    where student_id = ?
                    """, studentId);
        }
        return findApplicant(companyId, request.applicationId());
    }

    public StudentInterviewResponse createInterview(
            Long companyId, CreateCompanyInterviewRequest request) {
        findStudentIdForApplication(companyId, request.applicationId());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    insert into interviews (app_id, round_name, scheduled_at, meeting_link, status)
                    values (?, ?, ?, ?, cast('Scheduled' as interview_status))
                    """, new String[]{"interview_id"});
            statement.setLong(1, request.applicationId());
            statement.setString(2, request.roundName().trim());
            statement.setTimestamp(3, Timestamp.from(request.scheduledAt()));
            statement.setString(4, trimIfPresent(request.meetingLink()));
            return statement;
        }, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return the interview id");
        }
        return findInterview(companyId, generatedId.longValue());
    }

    public StudentInterviewResponse updateInterview(
            Long companyId, UpdateCompanyInterviewRequest request) {
        if (request.status() == null && request.feedback() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_VALIDATION",
                    "At least one interview field must be provided");
        }
        StringBuilder sql = new StringBuilder("update interviews set ");
        List<Object> parameters = new ArrayList<>();
        if (request.status() != null) {
            sql.append("status = cast(? as interview_status)");
            parameters.add(request.status());
        }
        if (request.feedback() != null) {
            if (!parameters.isEmpty()) sql.append(", ");
            sql.append("feedback = ?");
            parameters.add(trimIfPresent(request.feedback()));
        }
        sql.append("""
                 where interview_id = ?
                   and exists (
                       select 1 from applications a
                       join job_postings j on j.job_id = a.job_id
                       where a.app_id = interviews.app_id and j.company_id = ?
                   )
                """);
        parameters.add(request.interviewId());
        parameters.add(companyId);
        if (jdbcTemplate.update(sql.toString(), parameters.toArray()) == 0) {
            throw notFound("Interview was not found");
        }
        return findInterview(companyId, request.interviewId());
    }

    public String findSubmittedResumeUrl(Long companyId, Long applicationId) {
        return jdbcTemplate.query("""
                select a.submitted_resume_url
                from applications a
                join job_postings j on j.job_id = a.job_id
                where a.app_id = ? and j.company_id = ?
                """, rs -> rs.next() ? rs.getString(1) : null, applicationId, companyId);
    }

    private CompanyApplicantResponse findApplicant(Long companyId, Long applicationId) {
        List<ApplicantRow> rows = jdbcTemplate.query("""
                select a.app_id, s.student_id, s.student_name, u.email, s.phone_no,
                       d.department_name, s.cgpa, a.application_status,
                       a.submitted_resume_url, a.applied_at
                from applications a
                join job_postings j on j.job_id = a.job_id
                join students s on s.student_id = a.student_id
                join users u on u.user_id = s.user_id
                left join departments d on d.dept_id = s.dept_id
                where j.company_id = ? and a.app_id = ?
                """, (rs, rowNum) -> new ApplicantRow(
                rs.getLong("app_id"),
                rs.getLong("student_id"),
                rs.getString("student_name"),
                rs.getString("email"),
                rs.getString("phone_no"),
                rs.getString("department_name"),
                rs.getBigDecimal("cgpa"),
                rs.getString("application_status"),
                rs.getString("submitted_resume_url"),
                instant(rs, "applied_at")), companyId, applicationId);
        if (rows.isEmpty()) throw notFound("Application was not found");
        return toApplicantResponses(rows).getFirst();
    }

    private Long findStudentIdForApplication(Long companyId, Long applicationId) {
        List<Long> studentIds = jdbcTemplate.query("""
                select a.student_id
                from applications a
                join job_postings j on j.job_id = a.job_id
                where a.app_id = ? and j.company_id = ?
                """, (rs, rowNum) -> rs.getLong(1), applicationId, companyId);
        if (studentIds.isEmpty()) throw notFound("Application was not found");
        return studentIds.getFirst();
    }

    private StudentInterviewResponse findInterview(Long companyId, Long interviewId) {
        List<StudentInterviewResponse> interviews = jdbcTemplate.query("""
                select i.interview_id, i.round_name, i.scheduled_at,
                       i.meeting_link, i.status, i.feedback
                from interviews i
                join applications a on a.app_id = i.app_id
                join job_postings j on j.job_id = a.job_id
                where i.interview_id = ? and j.company_id = ?
                """, (rs, rowNum) -> mapInterview(rs), interviewId, companyId);
        if (interviews.isEmpty()) throw notFound("Interview was not found");
        return interviews.getFirst();
    }

    private List<CompanyApplicantResponse> toApplicantResponses(List<ApplicantRow> rows) {
        if (rows.isEmpty()) return List.of();
        List<Long> studentIds = rows.stream().map(ApplicantRow::studentId).distinct().toList();
        List<Long> applicationIds = rows.stream().map(ApplicantRow::applicationId).toList();
        String studentPlaceholders = String.join(",", java.util.Collections.nCopies(studentIds.size(), "?"));
        String applicationPlaceholders =
                String.join(",", java.util.Collections.nCopies(applicationIds.size(), "?"));
        Map<Long, List<StudentSkillResponse>> skillsByStudent = new HashMap<>();
        jdbcTemplate.query("""
                select skill_id, student_id, skill_name, proficiency_level
                from student_skills
                where student_id in (%s)
                order by skill_name
                """.formatted(studentPlaceholders), rs -> {
            StudentSkillResponse skill = new StudentSkillResponse(
                    rs.getLong("skill_id"),
                    rs.getString("skill_name"),
                    SkillLevel.valueOf(rs.getString("proficiency_level")));
            skillsByStudent.computeIfAbsent(rs.getLong("student_id"), ignored -> new ArrayList<>())
                    .add(skill);
        }, studentIds.toArray());
        Map<Long, List<StudentInterviewResponse>> interviewsByApplication = new HashMap<>();
        jdbcTemplate.query("""
                select interview_id, app_id, round_name, scheduled_at,
                       meeting_link, status, feedback
                from interviews
                where app_id in (%s)
                order by scheduled_at
                """.formatted(applicationPlaceholders), rs -> {
            StudentInterviewResponse interview = mapInterview(rs);
            interviewsByApplication.computeIfAbsent(rs.getLong("app_id"), ignored -> new ArrayList<>())
                    .add(interview);
        }, applicationIds.toArray());
        return rows.stream().map(row -> new CompanyApplicantResponse(
                row.applicationId(),
                row.studentId(),
                row.studentName(),
                row.email(),
                row.phoneNumber(),
                row.departmentName(),
                row.cgpa(),
                row.applicationStatus(),
                row.submittedResumeUrl(),
                row.appliedAt(),
                skillsByStudent.getOrDefault(row.studentId(), List.of()),
                interviewsByApplication.getOrDefault(row.applicationId(), List.of())))
                .toList();
    }

    private CompanyJobResponse mapJob(ResultSet rs, int rowNum) throws SQLException {
        Array skillsArray = rs.getArray("required_skills");
        List<String> skills = skillsArray == null ? List.of()
                : Arrays.stream((Object[]) skillsArray.getArray()).map(Object::toString).toList();
        return new CompanyJobResponse(
                rs.getLong("job_id"),
                rs.getString("job_title"),
                rs.getString("job_description"),
                rs.getBigDecimal("salary"),
                rs.getString("job_type"),
                rs.getString("location"),
                skills,
                rs.getBigDecimal("min_cgpa"),
                instant(rs, "application_deadline"),
                rs.getString("job_status"),
                rs.getInt("application_count"),
                rs.getString("visibility_scope"),
                List.of(),
                List.of());
    }

    private StudentInterviewResponse mapInterview(ResultSet rs) throws SQLException {
        return new StudentInterviewResponse(
                rs.getLong("interview_id"),
                rs.getString("round_name"),
                instant(rs, "scheduled_at"),
                rs.getString("meeting_link"),
                rs.getString("status"),
                rs.getString("feedback"));
    }

    private Array createSkillsArray(java.sql.Connection connection, List<String> skills)
            throws SQLException {
        String database = connection.getMetaData().getDatabaseProductName();
        String elementType = "PostgreSQL".equalsIgnoreCase(database) ? "text" : "varchar";
        return connection.createArrayOf(elementType, skills == null ? new Object[0] : skills.toArray());
    }

    private Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }

    private String trimIfPresent(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "ERR_NOT_FOUND", message);
    }

    private record ApplicantRow(
            Long applicationId,
            Long studentId,
            String studentName,
            String email,
            String phoneNumber,
            String departmentName,
            BigDecimal cgpa,
            String applicationStatus,
            String submittedResumeUrl,
            Instant appliedAt) {
    }
}
