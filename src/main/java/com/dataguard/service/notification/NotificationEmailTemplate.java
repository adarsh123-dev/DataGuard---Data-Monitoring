
package com.dataguard.service.notification;

import org.springframework.stereotype.Component;

@Component
public class NotificationEmailTemplate {

    private String createLayout(String title, String message, String details) {

        return """
                <!DOCTYPE html>
                <html>
                <body style="margin:0;padding:30px;background:#f4f7fb;
                            font-family:Arial,sans-serif;">

                    <div style="max-width:600px;margin:auto;background:white;
                                border-radius:12px;overflow:hidden;">

                        <div style="background:#2563eb;color:white;
                                    padding:25px;text-align:center;">
                            <h1 style="margin:0;">DataGuard</h1>
                            <p style="margin:8px 0 0;">
                                Data Quality Monitoring Platform
                            </p>
                        </div>

                        <div style="padding:30px;color:#334155;">

                            <h2 style="color:#0f172a;">%s</h2>

                            <p style="font-size:15px;line-height:1.7;">
                                %s
                            </p>

                            %s

                            <p style="margin-top:30px;">
                                Thank you for using DataGuard.
                            </p>

                        </div>

                        <div style="background:#f8fafc;padding:18px;
                                    text-align:center;color:#64748b;
                                    font-size:12px;">
                            This is an automated notification from DataGuard.
                        </div>

                    </div>

                </body>
                </html>
                """.formatted(title, message, details);
    }

    public String scanCompleted(String totalRecords, String issues) {

        return createLayout(
                "Quality Scan Completed",
                "Your data quality scan has been completed successfully.",
                "<p><b>Total Records:</b> " + totalRecords + "</p>"
                + "<p><b>Issues Detected:</b> " + issues + "</p>"
        );
    }

    public String cleaningCompleted(String cleanedRecords,
                                    String quarantinedRecords) {

        return createLayout(
                "Data Cleaning Completed",
                "Your automated data cleaning job has finished.",
                "<p><b>Cleaned Records:</b> " + cleanedRecords + "</p>"
                + "<p><b>Quarantined Records:</b> "
                + quarantinedRecords + "</p>"
        );
    }

    public String jobFailed(String jobName, String reason) {

        return createLayout(
                "Job Failed",
                "Unfortunately, one of your DataGuard jobs failed.",
                "<p><b>Job:</b> " + jobName + "</p>"
                + "<p><b>Reason:</b> " + reason + "</p>"
        );
    }

    public String issuesDetected(String totalIssues) {

        return createLayout(
                "Data Quality Issues Detected",
                "DataGuard detected quality issues in your data.",
                "<p><b>Total Issues:</b> " + totalIssues + "</p>"
        );
    }
}
