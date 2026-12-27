-- Run once on the database BEFORE starting the new backend.
-- Old jobs stay visible to all eligible colleges.
ALTER TABLE job_postings ADD COLUMN visibility_scope VARCHAR(30) NOT NULL DEFAULT 'ALL_COLLEGES';

-- One row for each (job, selected college). The primary key blocks duplicates.
CREATE TABLE job_visibility_colleges (
    job_id BIGINT NOT NULL REFERENCES job_postings(job_id) ON DELETE CASCADE,
    college_id BIGINT NOT NULL REFERENCES colleges(college_id) ON DELETE CASCADE,
    PRIMARY KEY (job_id, college_id)
);
