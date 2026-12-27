package com.team9.studentplacementportalbackend.student.dao;

import com.team9.studentplacementportalbackend.student.dto.StudentJobFilters;
import com.team9.studentplacementportalbackend.student.dto.StudentJobResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public class StudentJobDao {
    private static final String VISIBLE_JOB_QUERY = """
            select j.job_id, j.company_id, c.company_name, j.job_title, j.job_description,
                   j.salary, j.job_type, j.location, j.required_skills, j.min_cgpa,
                   j.application_deadline
            from job_postings j
            join college_company_approvals ca
              on ca.company_id = j.company_id
             and ca.college_id = ?
             and ca.status = 'Approved'
            join companies c on c.company_id = j.company_id
            where j.job_status = 'Open'
              and (j.visibility_scope = 'ALL_COLLEGES'
                or (j.visibility_scope = 'SELECTED_COLLEGES' and exists (
                      select 1 from job_visibility_colleges v
                      where v.job_id = j.job_id and v.college_id = ca.college_id))
                or (j.visibility_scope = 'EXCLUDE_SELECTED_COLLEGES' and not exists (
                      select 1 from job_visibility_colleges v
                      where v.job_id = j.job_id and v.college_id = ca.college_id)))
            """;

    private final JdbcTemplate jdbcTemplate;

    public StudentJobDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<StudentJobResponse> findVisibleJobs(
            Long collegeId, BigDecimal studentCgpa, StudentJobFilters filters) {
        StringBuilder sql = new StringBuilder(VISIBLE_JOB_QUERY);
        List<Object> parameters = new ArrayList<>();
        parameters.add(collegeId);
        addFilters(sql, parameters, filters);
        sql.append(" order by j.application_deadline asc, j.job_id desc");
        return jdbcTemplate.query(
                sql.toString(),
                (resultSet, rowNumber) -> mapJob(resultSet, rowNumber, studentCgpa),
                parameters.toArray());
    }

    public Optional<StudentJobResponse> findVisibleJob(
            Long collegeId, Long jobId, BigDecimal studentCgpa) {
        return jdbcTemplate.query(
                        VISIBLE_JOB_QUERY + " and j.job_id = ?",
                        (resultSet, rowNumber) -> mapJob(resultSet, rowNumber, studentCgpa),
                        collegeId,
                        jobId)
                .stream()
                .findFirst();
    }

    private void addFilters(StringBuilder sql, List<Object> parameters, StudentJobFilters filters) {
        if (filters.jobType() != null) {
            sql.append(" and j.job_type = cast(? as job_type)");
            parameters.add(filters.jobType());
        }
        if (filters.location() != null) {
            sql.append(" and lower(j.location) like lower(?)");
            parameters.add("%" + filters.location() + "%");
        }
        if (filters.minimumSalary() != null) {
            sql.append(" and j.salary >= ?");
            parameters.add(filters.minimumSalary());
        }
        if (filters.search() != null) {
            sql.append("""
                     and (
                         lower(j.job_title) like lower(?)
                         or lower(j.job_description) like lower(?)
                         or lower(c.company_name) like lower(?)
                         or lower(cast(j.required_skills as varchar)) like lower(?)
                     )
                    """);
            String search = "%" + filters.search() + "%";
            parameters.add(search);
            parameters.add(search);
            parameters.add(search);
            parameters.add(search);
        }
    }

    private StudentJobResponse mapJob(
            ResultSet resultSet, int rowNumber, BigDecimal studentCgpa) throws SQLException {
        Array skillsArray = resultSet.getArray("required_skills");
        List<String> requiredSkills = skillsArray == null
                ? List.of()
                : Arrays.stream((Object[]) skillsArray.getArray())
                        .map(Object::toString)
                        .toList();
        Timestamp deadline = resultSet.getTimestamp("application_deadline");
        BigDecimal minimumCgpa = resultSet.getBigDecimal("min_cgpa");
        return new StudentJobResponse(
                resultSet.getLong("job_id"),
                resultSet.getLong("company_id"),
                resultSet.getString("company_name"),
                resultSet.getString("job_title"),
                resultSet.getString("job_description"),
                resultSet.getBigDecimal("salary"),
                resultSet.getString("job_type"),
                resultSet.getString("location"),
                requiredSkills,
                minimumCgpa,
                deadline == null ? null : deadline.toInstant(),
                studentCgpa != null && (minimumCgpa == null || studentCgpa.compareTo(minimumCgpa) >= 0));
    }
}
