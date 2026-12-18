package com.dataguard.dto.datasource;

import jakarta.validation.constraints.NotNull;

public record CleaningRequest(

        @NotNull(message = "Quality scan ID is required")
        Long qualityScanId

) {
}