
package com.dataguard.service.notification;

import java.nio.file.Path;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import com.dataguard.entity.NotificationPreference;
import com.dataguard.entity.User;
import com.dataguard.repository.NotificationPreferenceRepository;
import com.dataguard.repository.UserRepository;

@Service
public class NotificationDispatchService {

    private final EmailService emailService;
    private final NotificationEmailTemplate emailTemplate;
    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public NotificationDispatchService(
            EmailService emailService,
            NotificationEmailTemplate emailTemplate,
            NotificationPreferenceRepository preferenceRepository,
            UserRepository userRepository) {

        this.emailService = emailService;
        this.emailTemplate = emailTemplate;
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public void sendScanCompleted(
            String userEmail,
            long totalRecords,
            long totalIssues) {

        sendNotification(
                userEmail,
                "scanCompleted",
                "DataGuard - Quality Scan Completed",
                emailTemplate.scanCompleted(
                        String.valueOf(totalRecords),
                        String.valueOf(totalIssues))
        );
    }

    @Transactional(readOnly = true)
    public void sendIssuesDetected(
            String userEmail,
            long totalIssues) {

        sendNotification(
                userEmail,
                "issuesDetected",
                "DataGuard - Quality Issues Detected",
                emailTemplate.issuesDetected(
                        String.valueOf(totalIssues))
        );
    }

    // Cleaning completed email with CSV attachment
    @Transactional(readOnly = true)
    public void sendCleaningCompleted(
            String userEmail,
            long cleanedRecords,
            long quarantinedRecords,
            Path cleanedFilePath) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        NotificationPreference preference =
                preferenceRepository.findByUserId(user.getId())
                        .orElse(null);

        // Check notification preferences
        if (preference != null) {

            if (!preference.isNotificationsEnabled()
                    || !preference.isCleaningCompleted()) {
                return;
            }
        }

        String recipient = getRecipient(user, preference);

        String htmlContent = emailTemplate.cleaningCompleted(
                String.valueOf(cleanedRecords),
                String.valueOf(quarantinedRecords)
        );

        emailService.sendHtmlEmailWithAttachment(
                recipient,
                "DataGuard - Data Cleaning Completed",
                htmlContent,
                cleanedFilePath
        );
    }

    @Transactional(readOnly = true)
    public void sendJobFailed(
            String userEmail,
            String jobName,
            String reason) {

        sendNotification(
                userEmail,
                "jobFailed",
                "DataGuard - Job Failed",
                emailTemplate.jobFailed(
                        HtmlUtils.htmlEscape(jobName),
                        HtmlUtils.htmlEscape(reason))
        );
    }

    @Transactional(readOnly = true)
    public void sendTestEmail(String userEmail) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        NotificationPreference preference =
                preferenceRepository.findByUserId(user.getId())
                        .orElse(null);

        String recipient = getRecipient(user, preference);

        String htmlContent = """
                <html>
                    <body style="font-family: Arial, sans-serif;">
                        <h2>Welcome to DataGuard!</h2>
                        <p>Your email notification settings are working correctly.</p>
                        <p>You will receive updates about your data quality scans
                        and cleaning activities.</p>
                        <br>
                        <p>Regards,<br>DataGuard Team</p>
                    </body>
                </html>
                """;

        emailService.sendHtmlEmail(
                recipient,
                "DataGuard - Test Email",
                htmlContent
        );
    }

    private void sendNotification(
            String userEmail,
            String notificationType,
            String subject,
            String htmlContent) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        NotificationPreference preference =
                preferenceRepository.findByUserId(user.getId())
                        .orElse(null);

        if (preference != null) {

            if (!preference.isNotificationsEnabled()) {
                return;
            }

            boolean enabled = switch (notificationType) {

                case "scanCompleted" ->
                        preference.isScanCompleted();

                case "issuesDetected" ->
                        preference.isIssuesDetected();

                case "cleaningCompleted" ->
                        preference.isCleaningCompleted();

                case "jobFailed" ->
                        preference.isJobFailed();

                default -> false;
            };

            if (!enabled) {
                return;
            }
        }

        String recipient = getRecipient(user, preference);

        emailService.sendHtmlEmail(
                recipient,
                subject,
                htmlContent
        );
    }

    private String getRecipient(
            User user,
            NotificationPreference preference) {

        if (preference == null
                || preference.getNotificationEmail() == null
                || preference.getNotificationEmail().isBlank()) {

            return user.getEmail();
        }

        return preference.getNotificationEmail().trim();
    }
}
