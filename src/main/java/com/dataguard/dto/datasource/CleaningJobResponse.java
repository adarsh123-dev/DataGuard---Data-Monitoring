package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

import com.dataguard.entity.CleaningJobStatus;

public record CleaningJobResponse(

        Long id,
        Long qualityScanId,
        CleaningJobStatus status,
        Integer totalRecords,
        Integer cleanedRecords,
        Integer quarantinedRecords,
        Integer failedRecords,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        LocalDateTime createdAt

) {
}