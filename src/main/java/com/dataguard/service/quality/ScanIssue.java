
package com.dataguard.service.quality;

public record ScanIssue(
        String issueType,
        String description,
        Integer rowNumber,
        String columnName,
        String originalValue,
        String severity
) {
}
