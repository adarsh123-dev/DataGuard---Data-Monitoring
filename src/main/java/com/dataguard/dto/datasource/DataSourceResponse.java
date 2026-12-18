
package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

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
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {}
