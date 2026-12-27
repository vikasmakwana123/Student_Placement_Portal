package com.team9.studentplacementportalbackend.college.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.team9.studentplacementportalbackend.auth.dao.ApprovalStatus;

import java.time.Instant;

public record CollegeCompanyResponse(
        @JsonProperty("company_id") Long companyId,
        @JsonProperty("company_name") String companyName,
        String email,
        String website,
        @JsonProperty("contact_person") String contactPerson,
        @JsonProperty("contact_phone") String contactPhone,
        @JsonProperty("company_description") String companyDescription,
        ApprovalStatus status,
        @JsonProperty("reviewed_at") Instant reviewedAt
) {
}
