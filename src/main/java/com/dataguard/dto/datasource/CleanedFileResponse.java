package com.dataguard.dto.datasource;

public record CleanedFileResponse(
        Long cleaningJobId,
        String fileName,
        String message
) {
}