
package com.dataguard.service.quality;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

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
import com.dataguard.service.datasource.SharedDataReaderService;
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
    private final SharedDataReaderService sharedDataReaderService;

    @Value("${app.datasource.upload-dir:uploads}")
    private String uploadDirectory;

    public CleaningService(
            CleaningJobRepository cleaningJobRepository,
            QuarantinedRecordRepository quarantinedRecordRepository,
            QualityScanRepository qualityScanRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            NotificationDispatchService notificationDispatchService,
            SharedDataReaderService sharedDataReaderService) {

        this.cleaningJobRepository = cleaningJobRepository;
        this.quarantinedRecordRepository = quarantinedRecordRepository;
        this.qualityScanRepository = qualityScanRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.notificationDispatchService = notificationDispatchService;
        this.sharedDataReaderService = sharedDataReaderService;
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

        if (dataSource.getType() != DataSourceType.CSV
                && dataSource.getType() != DataSourceType.EXCEL) {

            throw new IllegalArgumentException(
                    "Cleaning is currently supported only for CSV and Excel files");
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

            // Read CSV or Excel using the shared reader
            List<String[]> rows =
                    sharedDataReaderService.readData(dataSource);

            if (rows.isEmpty()) {
                throw new IllegalStateException(
                        "Source file is empty");
            }

            String[] headers = rows.get(0);

            List<String[]> cleanedRows = new ArrayList<>();

            List<QuarantinedRecord> quarantinedRecords =
                    new ArrayList<>();

            int cleanedCount = 0;
            int quarantinedCount = 0;

            // Clean headers
            cleanedRows.add(cleanValues(headers));

            // Process data records
            for (int i = 1; i < rows.size(); i++) {

                String[] original = rows.get(i);

                String[] cleaned = cleanValues(original);

                String reason = validateRow(cleaned, headers);

                if (reason != null) {

                    QuarantinedRecord record =
                            new QuarantinedRecord();

                    record.setCleaningJob(job);
                    record.setRowNumber(i + 1);

                    record.setOriginalData(
                            convertToCsvRow(original));

                    record.setReason(reason);

                    quarantinedRecords.add(record);

                    quarantinedCount++;

                } else {

                    cleanedRows.add(cleaned);

                    cleanedCount++;
                }
            }

            // Save quarantined records
            quarantinedRecordRepository.saveAll(quarantinedRecords);

            // Generate output according to input format
            String cleanedFilePath;

            if (dataSource.getType() == DataSourceType.EXCEL) {

                cleanedFilePath = writeCleanedExcel(
                        job.getId(), cleanedRows);

            } else {

                cleanedFilePath = writeCleanedCsv(
                        job.getId(), cleanedRows);
            }

            // Verify generated attachment
            Path attachmentPath = Paths.get(cleanedFilePath);

            log.info("Generated cleaned file path: {}", cleanedFilePath);
            log.info("Attachment exists: {}", Files.exists(attachmentPath));
            log.info("Attachment readable: {}", Files.isReadable(attachmentPath));
            log.info("Attachment size: {} bytes", Files.size(attachmentPath));

            if (!Files.isRegularFile(attachmentPath)
                    || !Files.isReadable(attachmentPath)
                    || Files.size(attachmentPath) == 0) {

                throw new IOException(
                        "Generated cleaned attachment is missing, unreadable, or empty");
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

            // Send completion email with cleaned file attachment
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

    // CONVERT ONE ROW INTO VALID CSV FORMAT
    private String convertToCsvRow(String[] values) throws IOException {

        try (StringWriter stringWriter = new StringWriter();
             CSVPrinter csvPrinter =
                     new CSVPrinter(stringWriter, CSVFormat.DEFAULT)) {

            csvPrinter.printRecord((Object[]) values);

            return stringWriter.toString().stripTrailing();
        }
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

        try (var writer = Files.newBufferedWriter(
                    output, StandardCharsets.UTF_8);

             CSVPrinter csvPrinter =
                    new CSVPrinter(writer, CSVFormat.DEFAULT)) {

            for (String[] row : rows) {
                csvPrinter.printRecord((Object[]) row);
            }
        }

        return output.toAbsolutePath().toString();
    }

    // WRITE CLEANED EXCEL FILE
    private String writeCleanedExcel(
            Long jobId,
            List<String[]> rows) throws IOException {

        Path directory = Paths.get(uploadDirectory, "cleaned");

        Files.createDirectories(directory);

        Path output = directory.resolve(
                "cleaned_" + jobId + ".xlsx");

        log.info(
                "Cleaned Excel output path: {}",
                output.toAbsolutePath()
        );

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream outputStream =
                     new FileOutputStream(output.toFile())) {

            Sheet sheet = workbook.createSheet("Cleaned Data");

            for (int i = 0; i < rows.size(); i++) {

                Row excelRow = sheet.createRow(i);

                String[] values = rows.get(i);

                for (int j = 0; j < values.length; j++) {

                    Cell cell = excelRow.createCell(j);

                    cell.setCellValue(
                            values[j] == null ? "" : values[j]);
                }
            }

            // Automatically adjust column widths
            if (!rows.isEmpty()) {

                int columnCount = rows.get(0).length;

                for (int i = 0; i < columnCount; i++) {
                    sheet.autoSizeColumn(i);
                }
            }

            workbook.write(outputStream);
        }

        return output.toAbsolutePath().toString();
    }
}
