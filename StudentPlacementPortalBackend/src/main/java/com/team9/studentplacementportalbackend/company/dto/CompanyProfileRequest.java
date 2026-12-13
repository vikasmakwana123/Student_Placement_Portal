package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyProfileRequest(
        @JsonProperty("company_name") @NotBlank @Size(max = 255) String companyName,
        @Size(max = 2000) @Pattern(regexp = "^$|^https?://.+$", message = "must be an http or https URL")
        String website,
        @JsonProperty("contact_person") @Size(max = 150) String contactPerson,
        @JsonProperty("contact_phone") @Size(max = 20) String contactPhone,
        @JsonProperty("company_description") @Size(max = 5000) String companyDescription
) {
}
