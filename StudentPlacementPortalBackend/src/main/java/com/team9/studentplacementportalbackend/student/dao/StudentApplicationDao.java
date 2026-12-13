package com.team9.studentplacementportalbackend.student.dao;

import com.team9.studentplacementportalbackend.api.ApiException;
import com.team9.studentplacementportalbackend.student.dto.StudentApplicationResponse;
import com.team9.studentplacementportalbackend.student.dto.StudentInterviewResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StudentApplicationDao {
    private final JdbcTemplate jdbcTemplate;

    public StudentApplicationDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsForStudentAndJob(Long studentId, Long jobId) {
        Boolean exists = jdbcTemplate.queryForObject(
                "select exists(select 1 from applications where student_id = ? and job_id = ?)",
                Boolean.class,
                studentId,
                jobId);
        return Boolean.TRUE.equals(exists);
    }

    public boolean hasResumeSnapshot(Long studentId, String resumeUrl) {
        Boolean exists = jdbcTemplate.queryForObject(
                "select exists(select 1 from applications "
                        + "where student_id = ? and submitted_resume_url = ?)",
                Boolean.class,
                studentId,
                resumeUrl);
        return Boolean.TRUE.equals(exists);
    }

    public StudentApplicationResponse createApplication(
            Long studentId, Long jobId, String submittedResumeUrl) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcTemplate.update(connection -> {
                PreparedStatement statement = connection.prepareStatement("""
                        insert into applications (
                            student_id, job_id, application_status, submitted_resume_url
                        ) values (?, ?, 'Applied', ?)
                        """, new String[]{"app_id"});
                statement.setLong(1, studentId);
                statement.setLong(2, jobId);
                statement.setString(3, submittedResumeUrl);
                return statement;
            }, keyHolder);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "ERR_CONFLICT",
                    "An application for this job already exists");
        }
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return the application id");
        }
        return findApplication(generatedId.longValue(), studentId);
    }

    public List<StudentApplicationResponse> listByStudentId(Long studentId) {
        List<ApplicationRow> rows = jdbcTemplate.query("""
                select a.app_id, a.job_id, j.job_title, c.company_name, j.salary,
                       a.application_status, a.submitted_resume_url, a.applied_at
                from applications a
                join job_postings j on j.job_id = a.job_id
                join companies c on c.company_id = j.company_id
                where a.student_id = ?
                order by a.applied_at desc, a.app_id desc
                """, this::mapApplication, studentId);
        return toResponses(rows);
    }

    private StudentApplicationResponse findApplication(Long applicationId, Long studentId) {
        ApplicationRow row = jdbcTemplate.query("""
                select a.app_id, a.job_id, j.job_title, c.company_name, j.salary,
                       a.application_status, a.submitted_resume_url, a.applied_at
                from applications a
                join job_postings j on j.job_id = a.job_id
                join companies c on c.company_id = j.company_id
                where a.app_id = ? and a.student_id = ?
                """, resultSet -> resultSet.next() ? mapApplication(resultSet, 0) : null,
                applicationId,
                studentId);
        if (row == null) {
            throw new ApiException(org.springframework.http.HttpStatus.NOT_FOUND, "ERR_NOT_FOUND",
                    "Created application was not found");
        }
        return toResponses(List.of(row)).getFirst();
    }

    private List<StudentApplicationResponse> toResponses(List<ApplicationRow> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(rows.size(), "?"));
        Object[] applicationIds = rows.stream().map(ApplicationRow::applicationId).toArray();
        Map<Long, List<StudentInterviewResponse>> interviewsByApplication = new HashMap<>();
        jdbcTemplate.query("""
                select interview_id, app_id, round_name, scheduled_at,
                       meeting_link, status, feedback
                from interviews
                where app_id in (%s)
                order by scheduled_at
                """.formatted(placeholders), resultSet -> {
            StudentInterviewResponse interview = mapInterview(resultSet);
            interviewsByApplication.computeIfAbsent(resultSet.getLong("app_id"), ignored -> new ArrayList<>())
                    .add(interview);
        }, applicationIds);

        return rows.stream()
                .map(row -> new StudentApplicationResponse(
                        row.applicationId(),
                        row.jobId(),
                        row.jobTitle(),
                        row.companyName(),
                        row.salary(),
                        row.applicationStatus(),
                        row.submittedResumeUrl(),
                        row.appliedAt(),
                        interviewsByApplication.getOrDefault(row.applicationId(), List.of())))
                .toList();
    }

    private ApplicationRow mapApplication(ResultSet resultSet, int rowNumber) throws SQLException {
        Timestamp appliedAt = resultSet.getTimestamp("applied_at");
        return new ApplicationRow(
                resultSet.getLong("app_id"),
                resultSet.getLong("job_id"),
                resultSet.getString("job_title"),
                resultSet.getString("company_name"),
                resultSet.getBigDecimal("salary"),
                resultSet.getString("application_status"),
                resultSet.getString("submitted_resume_url"),
                appliedAt == null ? null : appliedAt.toInstant());
    }

    private StudentInterviewResponse mapInterview(ResultSet resultSet) throws SQLException {
        Timestamp scheduledAt = resultSet.getTimestamp("scheduled_at");
        return new StudentInterviewResponse(
                resultSet.getLong("interview_id"),
                resultSet.getString("round_name"),
                scheduledAt == null ? null : scheduledAt.toInstant(),
                resultSet.getString("meeting_link"),
                resultSet.getString("status"),
                resultSet.getString("feedback"));
    }

    private record ApplicationRow(
            Long applicationId,
            Long jobId,
            String jobTitle,
            String companyName,
            java.math.BigDecimal salary,
            String applicationStatus,
            String submittedResumeUrl,
            java.time.Instant appliedAt) {
    }
}
