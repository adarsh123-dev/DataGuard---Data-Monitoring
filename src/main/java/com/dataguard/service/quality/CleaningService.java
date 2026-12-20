
package com.dataguard.service.quality;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dataguard.entity.CleaningJob;
import com.dataguard.entity.CleaningJobStatus;
import com.dataguard.entity.DataSource;
import com.dataguard.entity.DataSourceType;
import com.dataguard.entity.QualityScan;
import com.dataguard.entity.QuarantinedRecord;
import com.dataguard.entity.User;
import com.dataguard.repository.CleaningJobRepository;
import com.dataguard.repository.QuarantinedRecordRepository;
import com.dataguard.repository.QualityScanRepository;
import com.dataguard.repository.UserRepository;
import com.dataguard.service.audit.AuditLogService;
import com.dataguard.service.notification.NotificationDispatchService;

@Service
public class CleaningService {

    private static final Logger log =
            LoggerFactory.getLogger(CleaningService.class);

    private final CleaningJobRepository cleaningJobRepository;
    private final QuarantinedRecordRepository quarantinedRecordRepository;
    private final QualityScanRepository qualityScanRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationDispatchService notificationDispatchService;

    @Value("${app.datasource.upload-dir:uploads}")
    private String uploadDirectory;

    public CleaningService(
            CleaningJobRepository cleaningJobRepository,
            QuarantinedRecordRepository quarantinedRecordRepository,
            QualityScanRepository qualityScanRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            NotificationDispatchService notificationDispatchService) {

        this.cleaningJobRepository = cleaningJobRepository;
        this.quarantinedRecordRepository = quarantinedRecordRepository;
        this.qualityScanRepository = qualityScanRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.notificationDispatchService = notificationDispatchService;
    }

    // START DATA CLEANING
    @Transactional
    public CleaningJob startCleaning(Long qualityScanId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        QualityScan scan = qualityScanRepository
                .findByIdAndDataSourceUserId(qualityScanId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Quality scan not found"));

        DataSource dataSource = scan.getDataSource();

        if (dataSource.getType() != DataSourceType.CSV) {
            throw new IllegalArgumentException(
                    "Only CSV cleaning is supported currently");
        }

        if (dataSource.getFilePath() == null
                || dataSource.getFilePath().isBlank()) {
            throw new IllegalArgumentException(
                    "Source file path is missing");
        }

        CleaningJob job = new CleaningJob();

        job.setQualityScan(scan);
        job.setStatus(CleaningJobStatus.PROCESSING);
        job.setStartedAt(LocalDateTime.now());

        job = cleaningJobRepository.save(job);

        auditLogService.logActivity(
                email,
                "CLEANING_STARTED",
                "Started data cleaning for quality scan ID: " + qualityScanId,
                "CLEANING_JOB",
                job.getId(),
                null
        );

        try {

            log.info("Starting cleaning for scan ID: {}", qualityScanId);
            log.info("Source file path: {}", dataSource.getFilePath());

            List<String[]> rows = readCsv(dataSource.getFilePath());

            if (rows.isEmpty()) {
                throw new IllegalStateException("CSV file is empty");
            }

            String[] headers = rows.get(0);

            List<String[]> cleanedRows = new ArrayList<>();
            List<QuarantinedRecord> quarantinedRecords =
                    new ArrayList<>();

            int cleanedCount = 0;
            int quarantinedCount = 0;

            cleanedRows.add(cleanValues(headers));

            for (int i = 1; i < rows.size(); i++) {

                String[] original = rows.get(i);
                String[] cleaned = cleanValues(original);

                String reason = validateRow(cleaned, headers);

                if (reason != null) {

                    QuarantinedRecord record =
                            new QuarantinedRecord();

                    record.setCleaningJob(job);
                    record.setRowNumber(i + 1);
                    record.setOriginalData(String.join(",", original));
                    record.setReason(reason);

                    quarantinedRecords.add(record);
                    quarantinedCount++;

                } else {

                    cleanedRows.add(cleaned);
                    cleanedCount++;
                }
            }

            quarantinedRecordRepository.saveAll(quarantinedRecords);

            // Generate cleaned CSV file
            String cleanedFilePath =
                    writeCleanedCsv(job.getId(), cleanedRows);

            // Verify generated attachment
            Path attachmentPath = Paths.get(cleanedFilePath);

            log.info("Generated cleaned CSV path: {}", cleanedFilePath);
            log.info("Attachment exists: {}", Files.exists(attachmentPath));
            log.info("Attachment readable: {}", Files.isReadable(attachmentPath));
            log.info("Attachment size: {} bytes", Files.size(attachmentPath));

            if (!Files.isRegularFile(attachmentPath)
                    || !Files.isReadable(attachmentPath)
                    || Files.size(attachmentPath) == 0) {

                throw new IOException(
                        "Generated cleaned CSV attachment is missing, unreadable, or empty");
            }

            // Save generated file path
            job.setCleanedFilePath(cleanedFilePath);

            job.setTotalRecords(rows.size() - 1);
            job.setCleanedRecords(cleanedCount);
            job.setQuarantinedRecords(quarantinedCount);
            job.setFailedRecords(0);
            job.setStatus(CleaningJobStatus.COMPLETED);
            job.setCompletedAt(LocalDateTime.now());

            CleaningJob savedJob = cleaningJobRepository.save(job);

            // Audit log
            auditLogService.logActivity(
                    email,
                    "CLEANING_COMPLETED",
                    "Data cleaning completed. Total records: "
                            + (rows.size() - 1)
                            + ", cleaned records: " + cleanedCount
                            + ", quarantined records: " + quarantinedCount,
                    "CLEANING_JOB",
                    savedJob.getId(),
                    null
            );

            log.info(
                    "Data cleaning completed for job ID: {}",
                    savedJob.getId()
            );

            // Send completion email with cleaned CSV attachment
            try {

                notificationDispatchService.sendCleaningCompleted(
                        email,
                        cleanedCount,
                        quarantinedCount,
                        attachmentPath
                );

                log.info(
                        "Cleaning completion notification processed for job ID: {}",
                        savedJob.getId()
                );

            } catch (Exception emailException) {

                log.error(
                        "Unable to send cleaning completion email for job ID: {}",
                        savedJob.getId(),
                        emailException
                );
            }

            return savedJob;

        } catch (Exception exception) {

            log.error(
                    "Data cleaning failed for scan ID: {}",
                    qualityScanId,
                    exception
            );

            job.setStatus(CleaningJobStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());

            cleaningJobRepository.save(job);

            auditLogService.logActivity(
                    email,
                    "CLEANING_FAILED",
                    "Data cleaning failed. Reason: "
                            + exception.getMessage(),
                    "CLEANING_JOB",
                    job.getId(),
                    null
            );

            throw new IllegalStateException(
                    "Data cleaning failed", exception);
        }
    }

    // GET CLEANING HISTORY
    public List<CleaningJob> getAllCleaningJobs(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return cleaningJobRepository
                .findAllByQualityScanDataSourceUserIdOrderByCreatedAtDesc(
                        user.getId());
    }

    // READ CSV FILE
    private List<String[]> readCsv(String filePath)
            throws IOException {

        List<String[]> rows = new ArrayList<>();

        Path sourcePath = Paths.get(filePath);

        log.info(
                "Absolute source path: {}",
                sourcePath.toAbsolutePath()
        );

        if (!Files.exists(sourcePath)) {
            throw new IOException(
                    "Source CSV file not found: "
                            + sourcePath.toAbsolutePath());
        }

        try (BufferedReader reader = Files.newBufferedReader(
                sourcePath, StandardCharsets.UTF_8)) {

            String line;

            while ((line = reader.readLine()) != null) {
                rows.add(line.split(",", -1));
            }
        }

        return rows;
    }

    // REMOVE EXTRA SPACES
    private String[] cleanValues(String[] values) {

        String[] cleaned = new String[values.length];

        for (int i = 0; i < values.length; i++) {

            cleaned[i] = values[i] == null
                    ? ""
                    : values[i].trim();
        }

        return cleaned;
    }

    // VALIDATE RECORD
    private String validateRow(String[] row, String[] headers) {

        for (int i = 0; i < row.length; i++) {

            if (row[i].isBlank()) {
                return "Missing value in column: "
                        + (i < headers.length
                                ? headers[i]
                                : "Unknown");
            }

            if (i < headers.length) {

                String column = headers[i].toLowerCase();

                if (column.contains("email")
                        && !row[i].matches(
                                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

                    return "Invalid email format";
                }

                if (column.contains("age")
                        || column.contains("salary")
                        || column.contains("amount")
                        || column.contains("quantity")) {

                    try {
                        Double.parseDouble(row[i]);

                    } catch (NumberFormatException exception) {

                        return "Invalid numeric value in column: "
                                + headers[i];
                    }
                }
            }
        }

        return null;
    }

    // WRITE CLEANED CSV FILE
    private String writeCleanedCsv(
            Long jobId,
            List<String[]> rows) throws IOException {

        Path directory = Paths.get(uploadDirectory, "cleaned");

        Files.createDirectories(directory);

        Path output = directory.resolve(
                "cleaned_" + jobId + ".csv");

        log.info(
                "Cleaned CSV output path: {}",
                output.toAbsolutePath()
        );

        try (BufferedWriter writer = Files.newBufferedWriter(
                output, StandardCharsets.UTF_8)) {

            for (String[] row : rows) {

                writer.write(String.join(",", row));
                writer.newLine();
            }
        }

        return output.toAbsolutePath().toString();
    }
}
