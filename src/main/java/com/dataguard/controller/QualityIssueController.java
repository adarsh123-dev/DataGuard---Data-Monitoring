package com.dataguard.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dataguard.dto.datasource.QualityIssueResponse;
import com.dataguard.entity.QualityIssue;
import com.dataguard.service.quality.QualityIssueService;

@RestController
@RequestMapping("/api/quality-scans")
public class QualityIssueController {

    private final QualityIssueService qualityIssueService;

    public QualityIssueController(QualityIssueService qualityIssueService) {
        this.qualityIssueService = qualityIssueService;
    }

    @GetMapping("/{scanId}/issues")
    public ResponseEntity<List<QualityIssueResponse>> getIssuesByScanId(
            @PathVariable Long scanId,
            @AuthenticationPrincipal UserDetails userDetails) {

        List<QualityIssueResponse> responses = qualityIssueService
                .getIssuesByScanId(scanId, userDetails.getUsername())
                .stream()
                .map(this::mapToResponse)
                .toList();

        return ResponseEntity.ok(responses);
    }

    private QualityIssueResponse mapToResponse(QualityIssue issue) {

        return new QualityIssueResponse(
                issue.getId(),
                issue.getQualityScan().getId(),
                issue.getIssueType(),
                issue.getDescription(),
                issue.getRowNumber(),
                issue.getColumnName(),
                issue.getOriginalValue(),
                issue.getSeverity(),
                issue.getCreatedAt()
        );
    }
}