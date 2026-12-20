
package com.dataguard.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.dataguard.dto.audit.AuditLogResponse;
import com.dataguard.service.audit.AuditLogService;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    // Get all audit logs of logged-in user
    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> getMyAuditLogs(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        validatePagination(page, size);

        return ResponseEntity.ok(
                auditLogService.getMyAuditLogs(
                        authentication.getName(), page, size));
    }

    // Search audit logs by action
    @GetMapping("/search")
    public ResponseEntity<Page<AuditLogResponse>> searchAuditLogs(
            Authentication authentication,
            @RequestParam String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        validatePagination(page, size);

        return ResponseEntity.ok(
                auditLogService.searchAuditLogs(
                        authentication.getName(),
                        action,
                        page,
                        size));
    }

    // Get one audit log
    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponse> getAuditLogById(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                auditLogService.getAuditLogById(
                        id, authentication.getName()));
    }

    // Get audit log count
    @GetMapping("/count")
    public ResponseEntity<Long> getMyAuditLogCount(
            Authentication authentication) {

        return ResponseEntity.ok(
                auditLogService.getMyAuditLogCount(
                        authentication.getName()));
    }

    private void validatePagination(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page must be non-negative and size must be between 1 and 100");
        }
    }
}
