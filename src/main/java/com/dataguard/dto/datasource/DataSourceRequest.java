
package com.dataguard.dto.datasource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.dataguard.entity.ApiAuthType;
import com.dataguard.entity.DataSourceType;

public record DataSourceRequest(

    @NotBlank(message = "Source name is required")
    @Size(max = 150, message = "Name cannot exceed 150 characters")
    String name,

    @NotNull(message = "Source type is required")
    DataSourceType type,

    @Size(max = 500, message = "Description is too long")
    String description,

    // MySQL connection details
    String connectionUrl,

    String username,

    String password,

    // REST API connection details
    String apiEndpoint,

    ApiAuthType apiAuthType,

    @Size(max = 255, message = "API authentication key cannot exceed 255 characters")
    String apiAuthKey,

    String apiAuthValue

) {}
