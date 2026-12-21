
package com.dataguard.service.notification;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class EmailService {

    private static final String BREVO_API_URL =
            "https://api.brevo.com/v3/smtp/email";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.mail.from}")
    private String senderEmail;

    @Value("${app.mail.api-key}")
    private String apiKey;

    public EmailService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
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

    // Common email sending method using Brevo REST API
    private void sendEmail(
            String recipient,
            String subject,
            String htmlContent,
            Path attachmentPath) {

        try {
            Map<String, Object> emailPayload = new java.util.HashMap<>();

            emailPayload.put(
                    "sender",
                    Map.of(
                            "name", "DataGuard",
                            "email", senderEmail
                    )
            );

            emailPayload.put(
                    "to",
                    List.of(Map.of("email", recipient))
            );

            emailPayload.put("subject", subject);
            emailPayload.put("htmlContent", htmlContent);

            // Add attachment when provided
            if (attachmentPath != null) {

                byte[] fileBytes = Files.readAllBytes(attachmentPath);

                String encodedFile =
                        Base64.getEncoder().encodeToString(fileBytes);

                emailPayload.put(
                        "attachment",
                        List.of(
                                Map.of(
                                        "name", attachmentPath
                                                .getFileName()
                                                .toString(),
                                        "content", encodedFile
                                )
                        )
                );
            }

            String requestBody =
                    objectMapper.writeValueAsString(emailPayload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BREVO_API_URL))
                    .timeout(Duration.ofSeconds(30))
                    .header("accept", "application/json")
                    .header("api-key", apiKey)
                    .header("content-type", "application/json")
                    .POST(
                            HttpRequest.BodyPublishers.ofString(requestBody)
                    )
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Brevo email API failed. HTTP Status: "
                                + response.statusCode()
                                + ", Response: "
                                + response.body()
                );
            }

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to prepare or send email notification",
                    exception
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Email sending was interrupted",
                    exception
            );
        }
    }
}
