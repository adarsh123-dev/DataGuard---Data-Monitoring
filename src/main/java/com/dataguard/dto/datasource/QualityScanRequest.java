
package com.dataguard.dto.datasource;

import jakarta.validation.constraints.NotNull;

public record QualityScanRequest(

    @NotNull(message = "Data source ID is required")
    Long dataSourceId

) {}
