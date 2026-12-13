package com.team9.studentplacementportalbackend.admin.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminMetricsDao {
    private final JdbcTemplate jdbcTemplate;

    public AdminMetricsDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long countOpenJobs() {
        return jdbcTemplate.queryForObject(
                "select count(*) from job_postings "
                        + "where job_status = 'Open' and application_deadline > CURRENT_TIMESTAMP",
                Long.class);
    }
}
