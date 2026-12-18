
package com.dataguard.controller;

import java.util.List;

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
    public ResponseEntity<List<AuditLogResponse>> getMyAuditLogs(
            Authentication authentication) {

        return ResponseEntity.ok(
                auditLogService.getMyAuditLogs(
                        authentication.getName()));
    }

    // Get one audit log
    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponse> getAuditLogById(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                auditLogService.getAuditLogById(
                        id,
                        authentication.getName()));
    }

    // Get audit log count
    @GetMapping("/count")
    public ResponseEntity<Long> getMyAuditLogCount(
            Authentication authentication) {

        return ResponseEntity.ok(
                auditLogService.getMyAuditLogCount(
                        authentication.getName()));
    }
}
