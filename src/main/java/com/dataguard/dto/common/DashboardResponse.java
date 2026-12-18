package com.dataguard.dto.common;

public record DashboardResponse(
        Long totalDataSources,
        Long totalScans,
        Long totalRecords,
        Long totalValidRecords,
        Long totalInvalidRecords,
        Long totalIssues
) {
}