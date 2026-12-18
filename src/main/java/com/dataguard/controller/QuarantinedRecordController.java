
package com.dataguard.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.dataguard.dto.datasource.QuarantinedRecordResponse;
import com.dataguard.entity.QuarantinedRecord;
import com.dataguard.service.quality.QuarantinedRecordService;

@RestController
@RequestMapping("/api/cleaning")
public class QuarantinedRecordController {

    private final QuarantinedRecordService quarantinedRecordService;

    public QuarantinedRecordController(
            QuarantinedRecordService quarantinedRecordService) {
        this.quarantinedRecordService = quarantinedRecordService;
    }

    @GetMapping("/{cleaningJobId}/quarantined-records")
    public ResponseEntity<List<QuarantinedRecordResponse>> getQuarantinedRecords(
            @PathVariable Long cleaningJobId,
            @AuthenticationPrincipal UserDetails userDetails) {

        List<QuarantinedRecordResponse> responses =
                quarantinedRecordService
                        .getQuarantinedRecords(
                                cleaningJobId,
                                userDetails.getUsername())
                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        return ResponseEntity.ok(responses);
    }

    private QuarantinedRecordResponse mapToResponse(
            QuarantinedRecord record) {

        return new QuarantinedRecordResponse(
                record.getId(),
                record.getCleaningJob().getId(),
                record.getRowNumber(),
                record.getOriginalData(),
                record.getReason(),
                record.getCreatedAt()
        );
    }
}
