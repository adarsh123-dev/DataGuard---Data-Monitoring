
package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

import com.dataguard.entity.QualityScanStatus;

public record QualityScanResponse(

    Long id,
    Long dataSourceId,
    QualityScanStatus status,
    Integer totalRecords,
    Integer validRecords,
    Integer invalidRecords,
    Integer totalIssues,
    LocalDateTime startedAt,
    LocalDateTime completedAt,
    LocalDateTime createdAt

) {}
