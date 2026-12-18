
package com.dataguard.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.dataguard.dto.datasource.CleaningRequest;
import com.dataguard.dto.datasource.CleaningJobResponse;
import com.dataguard.entity.CleaningJob;
import com.dataguard.service.quality.CleaningService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cleaning")
public class CleaningController {

    private final CleaningService cleaningService;

    public CleaningController(CleaningService cleaningService) {
        this.cleaningService = cleaningService;
    }

    // START CLEANING
    @PostMapping("/start")
    public ResponseEntity<CleaningJobResponse> startCleaning(
            @Valid @RequestBody CleaningRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        CleaningJob job = cleaningService.startCleaning(
                request.qualityScanId(),
                userDetails.getUsername()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapToResponse(job));
    }

    // GET CLEANING HISTORY
    @GetMapping
    public ResponseEntity<List<CleaningJobResponse>> getAllCleaningJobs(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<CleaningJobResponse> responses = cleaningService
                .getAllCleaningJobs(userDetails.getUsername())
                .stream()
                .map(this::mapToResponse)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // MAP ENTITY TO RESPONSE DTO
    private CleaningJobResponse mapToResponse(CleaningJob job) {

        return new CleaningJobResponse(
                job.getId(),
                job.getQualityScan().getId(),
                job.getStatus(),
                job.getTotalRecords(),
                job.getCleanedRecords(),
                job.getQuarantinedRecords(),
                job.getFailedRecords(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getCreatedAt()
        );
    }
}
