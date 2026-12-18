
package com.dataguard.dto.audit;

import java.time.LocalDateTime;

public record AuditLogResponse(

        Long id,

        String action,

        String description,

        String entityType,

        Long entityId,

        String ipAddress,

        LocalDateTime createdAt

) {}
