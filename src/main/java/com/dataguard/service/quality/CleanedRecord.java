package com.dataguard.service.quality;

public record CleanedRecord(
        int rowNumber,
        String[] originalValues,
        String[] cleanedValues,
        boolean quarantined,
        String quarantineReason
) {
}