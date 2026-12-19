
package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

import com.dataguard.entity.ApiAuthType;
import com.dataguard.entity.DataSourceStatus;
import com.dataguard.entity.DataSourceType;

public record DataSourceResponse(

    Long id,

    String name,

    DataSourceType type,

    DataSourceStatus status,

    String description,

    String filePath,

    String connectionUrl,

    String username,

    String apiEndpoint,

    ApiAuthType apiAuthType,

    String apiAuthKey,

    LocalDateTime createdAt,

    LocalDateTime updatedAt

) {}
