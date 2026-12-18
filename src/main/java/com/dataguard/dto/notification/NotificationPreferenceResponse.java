
package com.dataguard.dto.notification;

import java.time.LocalDateTime;

public record NotificationPreferenceResponse(

        Long id,

        String notificationEmail,

        boolean notificationsEnabled,

        boolean scanCompleted,

        boolean issuesDetected,

        boolean cleaningCompleted,

        boolean jobFailed,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {}
