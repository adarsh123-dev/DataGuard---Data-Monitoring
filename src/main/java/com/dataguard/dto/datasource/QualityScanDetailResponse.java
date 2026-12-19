package com.dataguard.dto.datasource;

import java.time.LocalDateTime;
import java.util.List;

import com.dataguard.entity.QualityScanStatus;

public record QualityScanDetailResponse(

    Long id,
    Long dataSourceId,
    QualityScanStatus status,

    Integer totalRecords,
    Integer validRecords,
    Integer invalidRecords,
    Integer totalIssues,

    Double qualityScore,

    LocalDateTime startedAt,
    LocalDateTime completedAt,
    LocalDateTime createdAt,

    List<QualityIssueResponse> issues

) {}