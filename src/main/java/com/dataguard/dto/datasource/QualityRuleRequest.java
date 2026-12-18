
package com.dataguard.dto.datasource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QualityRuleRequest(

    @NotBlank(message = "Rule name is required")
    @Size(max = 150, message = "Rule name cannot exceed 150 characters")
    String ruleName,

    @NotBlank(message = "Rule type is required")
    @Size(max = 100, message = "Rule type cannot exceed 100 characters")
    String ruleType,

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    String description,

    @NotBlank(message = "Severity is required")
    String severity

) {}
