package com.team9.studentplacementportalbackend.college.dao;

import java.io.Serializable;
import java.util.Objects;

public class CollegeCompanyApprovalId implements Serializable {
    private Long collegeId;
    private Long companyId;

    public CollegeCompanyApprovalId() {
    }

    public CollegeCompanyApprovalId(Long collegeId, Long companyId) {
        this.collegeId = collegeId;
        this.companyId = companyId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CollegeCompanyApprovalId that)) {
            return false;
        }
        return Objects.equals(collegeId, that.collegeId)
                && Objects.equals(companyId, that.companyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(collegeId, companyId);
    }
}
