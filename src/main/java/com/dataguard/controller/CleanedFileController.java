
package com.dataguard.controller;

import java.io.IOException;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.dataguard.service.quality.CleanedFileService;

@RestController
@RequestMapping("/api/cleaning")
public class CleanedFileController {

    private final CleanedFileService cleanedFileService;

    public CleanedFileController(CleanedFileService cleanedFileService) {
        this.cleanedFileService = cleanedFileService;
    }

    @GetMapping("/{cleaningJobId}/download")
    public ResponseEntity<Resource> downloadCleanedFile(
            @PathVariable Long cleaningJobId,
            @AuthenticationPrincipal UserDetails userDetails)
            throws IOException {

        Resource resource = cleanedFileService.downloadCleanedFile(
                cleaningJobId,
                userDetails.getUsername()
        );

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"cleaned_" + cleaningJobId + ".csv\""
                )
                .body(resource);
    }
}
