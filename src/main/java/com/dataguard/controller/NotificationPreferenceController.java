
package com.dataguard.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.dataguard.dto.notification.NotificationPreferenceRequest;
import com.dataguard.dto.notification.NotificationPreferenceResponse;
import com.dataguard.service.notification.NotificationPreferenceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notifications/preferences")
public class NotificationPreferenceController {

    private final NotificationPreferenceService preferenceService;

    public NotificationPreferenceController(
            NotificationPreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public ResponseEntity<NotificationPreferenceResponse> getPreferences(
            Authentication authentication) {

        return ResponseEntity.ok(
                preferenceService.getPreferences(authentication.getName()));
    }

    @PutMapping
    public ResponseEntity<NotificationPreferenceResponse> updatePreferences(
            @Valid @RequestBody NotificationPreferenceRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                preferenceService.updatePreferences(
                        authentication.getName(), request));
    }
}
