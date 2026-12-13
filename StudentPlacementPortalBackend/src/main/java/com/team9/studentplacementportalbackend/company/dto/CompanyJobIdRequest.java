package com.team9.studentplacementportalbackend.company.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CompanyJobIdRequest(
        @JsonProperty("job_id") @NotNull @Positive Long jobId
) {
}
