package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

public record QuarantinedRecordResponse(

        Long id,
        Long cleaningJobId,
        Integer rowNumber,
        String originalData,
        String reason,
        LocalDateTime createdAt

) {
}