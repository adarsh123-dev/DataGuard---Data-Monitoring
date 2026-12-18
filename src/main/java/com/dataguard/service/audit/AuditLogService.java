
package com.dataguard.service.audit;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.dataguard.dto.audit.AuditLogResponse;
import com.dataguard.entity.AuditLog;
import com.dataguard.repository.AuditLogRepository;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    // Save audit activity in a separate transaction
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logActivity(
            String userEmail,
            String action,
            String description,
            String entityType,
            Long entityId,
            String ipAddress) {

        AuditLog auditLog = new AuditLog();

        auditLog.setUserEmail(userEmail);
        auditLog.setAction(action);
        auditLog.setDescription(description);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setIpAddress(ipAddress);

        auditLogRepository.save(auditLog);
    }

    // Retrieve all logs for logged-in user
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getMyAuditLogs(String userEmail) {

        return auditLogRepository
                .findAllByUserEmailOrderByCreatedAtDesc(userEmail)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Retrieve one log belonging to logged-in user
    @Transactional(readOnly = true)
    public AuditLogResponse getAuditLogById(
            Long id,
            String userEmail) {

        AuditLog auditLog = auditLogRepository
                .findByIdAndUserEmail(id, userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Audit log not found"));

        return mapToResponse(auditLog);
    }

    // Count audit logs
    @Transactional(readOnly = true)
    public long getMyAuditLogCount(String userEmail) {

        return auditLogRepository.countByUserEmail(userEmail);
    }

    private AuditLogResponse mapToResponse(AuditLog auditLog) {

        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getAction(),
                auditLog.getDescription(),
                auditLog.getEntityType(),
                auditLog.getEntityId(),
                auditLog.getIpAddress(),
                auditLog.getCreatedAt()
        );
    }
}
