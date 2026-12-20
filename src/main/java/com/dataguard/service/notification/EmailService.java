
package com.dataguard.service.notification;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Send normal HTML email
    public void sendHtmlEmail(
            String recipient,
            String subject,
            String htmlContent) {

        sendEmail(recipient, subject, htmlContent, null);
    }

    // Send HTML email with file attachment
    public void sendHtmlEmailWithAttachment(
            String recipient,
            String subject,
            String htmlContent,
            Path attachmentPath) {

        if (attachmentPath == null
                || !Files.isRegularFile(attachmentPath)
                || !Files.isReadable(attachmentPath)) {

            throw new IllegalArgumentException(
                    "Email attachment file does not exist or is not readable");
        }

        sendEmail(
                recipient,
                subject,
                htmlContent,
                attachmentPath
        );
    }

    // Common email sending method
    private void sendEmail(
            String recipient,
            String subject,
            String htmlContent,
            Path attachmentPath) {

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            if (attachmentPath != null) {
                FileSystemResource attachment =
                        new FileSystemResource(attachmentPath.toFile());

                helper.addAttachment(
                        attachmentPath.getFileName().toString(),
                        attachment
                );
            }

            mailSender.send(message);

        } catch (MessagingException | MailException exception) {

            exception.printStackTrace();

            throw new IllegalStateException(
                    "Unable to send email notification", exception);
        }
    }
}
