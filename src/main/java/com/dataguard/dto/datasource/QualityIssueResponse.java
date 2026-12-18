
package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

public record QualityIssueResponse(

    Long id,
    Long qualityScanId,
    String issueType,
    String description,
    Integer rowNumber,
    String columnName,
    String originalValue,
    String severity,
    LocalDateTime createdAt

) {}
