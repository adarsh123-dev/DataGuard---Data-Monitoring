
package com.dataguard.dto.notification;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record NotificationPreferenceRequest(

        @Email(message = "Please provide a valid email address")
        @Size(max = 254, message = "Email cannot exceed 254 characters")
        String notificationEmail,

        Boolean notificationsEnabled,

        Boolean scanCompleted,

        Boolean issuesDetected,

        Boolean cleaningCompleted,

        Boolean jobFailed
) {}
