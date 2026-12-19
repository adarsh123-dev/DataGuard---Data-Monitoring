
package com.dataguard.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.dataguard.dto.datasource.QualityScanRequest;
import com.dataguard.dto.datasource.QualityScanResponse;
import com.dataguard.dto.datasource.QualityScanDetailResponse;

import com.dataguard.entity.QualityScan;
import com.dataguard.service.quality.QualityScanService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/quality-scans")
public class QualityScanController {

    private final QualityScanService qualityScanService;

    public QualityScanController(
            QualityScanService qualityScanService) {

        this.qualityScanService = qualityScanService;
    }

    // Start a quality scan
    @PostMapping
    public ResponseEntity<QualityScanResponse> startScan(
            @Valid @RequestBody QualityScanRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        QualityScan scan = qualityScanService.startScan(
                request.dataSourceId(),
                userDetails.getUsername()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapToResponse(scan));
    }

    // Get all quality scans for logged-in user
    @GetMapping
    public ResponseEntity<List<QualityScanResponse>> getAllScans(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<QualityScanResponse> responses =
                qualityScanService.getAllScans(
                        userDetails.getUsername()
                )
                .stream()
                .map(this::mapToResponse)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // Get individual quality scan details
    @GetMapping("/{scanId}")
    public ResponseEntity<QualityScanDetailResponse> getScanDetails(
            @PathVariable Long scanId,
            @AuthenticationPrincipal UserDetails userDetails) {

        QualityScanDetailResponse response =
                qualityScanService.getScanDetails(
                        scanId,
                        userDetails.getUsername()
                );

        return ResponseEntity.ok(response);
    }

    // Convert entity to response DTO
    private QualityScanResponse mapToResponse(QualityScan scan) {

        return new QualityScanResponse(
                scan.getId(),
                scan.getDataSource().getId(),
                scan.getStatus(),
                scan.getTotalRecords(),
                scan.getValidRecords(),
                scan.getInvalidRecords(),
                scan.getTotalIssues(),
                scan.getStartedAt(),
                scan.getCompletedAt(),
                scan.getCreatedAt()
        );
    }
}
