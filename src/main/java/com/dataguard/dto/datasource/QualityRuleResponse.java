
package com.dataguard.dto.datasource;

import java.time.LocalDateTime;

public record QualityRuleResponse(

    Long id,
    String ruleName,
    String ruleType,
    String description,
    Boolean enabled,
    String severity,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {}
