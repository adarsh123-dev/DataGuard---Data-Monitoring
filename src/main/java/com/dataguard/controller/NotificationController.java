
package com.dataguard.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.dataguard.service.notification.NotificationDispatchService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationDispatchService notificationService;

    public NotificationController(
            NotificationDispatchService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping("/test")
    public ResponseEntity<Map<String, String>> sendTestEmail(
            Authentication authentication) {

        notificationService.sendTestEmail(authentication.getName());

        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Test email sent successfully."
        ));
    }
}
