
package com.dataguard.service.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dataguard.dto.notification.NotificationPreferenceRequest;
import com.dataguard.dto.notification.NotificationPreferenceResponse;
import com.dataguard.entity.NotificationPreference;
import com.dataguard.entity.User;
import com.dataguard.repository.NotificationPreferenceRepository;
import com.dataguard.repository.UserRepository;

@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public NotificationPreferenceService(
            NotificationPreferenceRepository preferenceRepository,
            UserRepository userRepository) {
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NotificationPreferenceResponse getPreferences(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        NotificationPreference preference =
                preferenceRepository.findByUserId(user.getId())
                        .orElseGet(() -> {
                            NotificationPreference newPreference =
                                    new NotificationPreference();
                            newPreference.setUser(user);
                            return preferenceRepository.save(newPreference);
                        });

        return mapToResponse(preference, user);
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(
            String email,
            NotificationPreferenceRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        NotificationPreference preference =
                preferenceRepository.findByUserId(user.getId())
                        .orElseGet(() -> {
                            NotificationPreference newPreference =
                                    new NotificationPreference();
                            newPreference.setUser(user);
                            return preferenceRepository.save(newPreference);
                        });

        if (request.notificationEmail() != null) {
            String notificationEmail = request.notificationEmail().trim();

            preference.setNotificationEmail(
                    notificationEmail.isEmpty() ? null : notificationEmail);
        }

        if (request.notificationsEnabled() != null) {
            preference.setNotificationsEnabled(request.notificationsEnabled());
        }

        if (request.scanCompleted() != null) {
            preference.setScanCompleted(request.scanCompleted());
        }

        if (request.issuesDetected() != null) {
            preference.setIssuesDetected(request.issuesDetected());
        }

        if (request.cleaningCompleted() != null) {
            preference.setCleaningCompleted(request.cleaningCompleted());
        }

        if (request.jobFailed() != null) {
            preference.setJobFailed(request.jobFailed());
        }

        NotificationPreference saved =
                preferenceRepository.save(preference);

        return mapToResponse(saved, user);
    }

    private NotificationPreferenceResponse mapToResponse(
            NotificationPreference preference,
            User user) {

        String email = preference.getNotificationEmail();

        if (email == null || email.isBlank()) {
            email = user.getEmail();
        }

        return new NotificationPreferenceResponse(
                preference.getId(),
                email,
                preference.isNotificationsEnabled(),
                preference.isScanCompleted(),
                preference.isIssuesDetected(),
                preference.isCleaningCompleted(),
                preference.isJobFailed(),
                preference.getCreatedAt(),
                preference.getUpdatedAt()
        );
    }
}
