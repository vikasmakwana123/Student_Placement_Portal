package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CompanyProfileResponse(
        @JsonProperty("company_id") Long companyId,
        String email,
        @JsonProperty("company_name") String companyName,
        String website,
        @JsonProperty("contact_person") String contactPerson,
        @JsonProperty("contact_phone") String contactPhone,
        @JsonProperty("company_description") String companyDescription
) {
}
