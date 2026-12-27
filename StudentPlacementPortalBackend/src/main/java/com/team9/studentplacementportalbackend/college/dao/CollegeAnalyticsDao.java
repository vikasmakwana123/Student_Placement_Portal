package com.team9.studentplacementportalbackend.college.dao;

import com.team9.studentplacementportalbackend.college.dto.CollegeAnalyticsResponse;
import com.team9.studentplacementportalbackend.college.dto.DepartmentBreakdownResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Repository
public class CollegeAnalyticsDao {
    private final JdbcTemplate jdbcTemplate;

    public CollegeAnalyticsDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public CollegeAnalyticsResponse getAnalytics(Long collegeId) {
        long[] counts = jdbcTemplate.queryForObject("""
                select count(*) as total,
                       coalesce(sum(case when placement_status = 'Placed' then 1 else 0 end), 0) as placed
                from students
                where college_id = ?
                """, (resultSet, rowNumber) ->
                new long[]{resultSet.getLong("total"), resultSet.getLong("placed")}, collegeId);

        PackageSummary packages = jdbcTemplate.queryForObject("""
                select max(offers.package_amount) as highest_package,
                       avg(offers.package_amount) as average_package
                from (
                    select s.student_id, max(j.salary) as package_amount
                    from students s
                    join applications a on a.student_id = s.student_id
                    join job_postings j on j.job_id = a.job_id
                    where s.college_id = ?
                      and s.placement_status = 'Placed'
                      and a.application_status = 'Offered'
                      and j.salary is not null
                    group by s.student_id
                ) offers
                """, (resultSet, rowNumber) -> new PackageSummary(
                resultSet.getBigDecimal("highest_package"),
                resultSet.getBigDecimal("average_package")), collegeId);

        List<DepartmentBreakdownResponse> departments = jdbcTemplate.query("""
                select d.department_name,
                       count(s.student_id) as total,
                       coalesce(sum(case when s.placement_status = 'Placed' then 1 else 0 end), 0) as placed
                from departments d
                left join students s on s.dept_id = d.dept_id
                where d.college_id = ?
                group by d.dept_id, d.department_name
                order by d.department_name
                """, (resultSet, rowNumber) -> new DepartmentBreakdownResponse(
                resultSet.getString("department_name"),
                resultSet.getLong("total"),
                resultSet.getLong("placed")), collegeId);

        double percentage = counts[0] == 0 ? 0
                : BigDecimal.valueOf(counts[1] * 100.0 / counts[0])
                        .setScale(1, RoundingMode.HALF_UP)
                        .doubleValue();
        return new CollegeAnalyticsResponse(
                counts[0], counts[1], percentage,
                packages.highestPackage(), packages.averagePackage(), departments);
    }

    private record PackageSummary(BigDecimal highestPackage, BigDecimal averagePackage) {
    }
}
