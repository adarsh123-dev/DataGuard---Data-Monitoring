
package com.dataguard.service.quality;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.dataguard.entity.DataSource;
import com.dataguard.entity.DataSourceType;
import com.dataguard.entity.QualityIssue;
import com.dataguard.entity.QualityScan;
import com.dataguard.entity.QualityScanStatus;
import com.dataguard.entity.User;

import com.dataguard.repository.DataSourceRepository;
import com.dataguard.repository.QualityIssueRepository;
import com.dataguard.repository.QualityScanRepository;
import com.dataguard.repository.UserRepository;

import com.dataguard.service.audit.AuditLogService;

@Service
public class QualityScanService {

    private final DataSourceRepository dataSourceRepository;
    private final QualityScanRepository qualityScanRepository;
    private final QualityIssueRepository qualityIssueRepository;
    private final UserRepository userRepository;
    private final DataQualityScannerService scannerService;
    private final AuditLogService auditLogService;

    public QualityScanService(
            DataSourceRepository dataSourceRepository,
            QualityScanRepository qualityScanRepository,
            QualityIssueRepository qualityIssueRepository,
            UserRepository userRepository,
            DataQualityScannerService scannerService,
            AuditLogService auditLogService) {

        this.dataSourceRepository = dataSourceRepository;
        this.qualityScanRepository = qualityScanRepository;
        this.qualityIssueRepository = qualityIssueRepository;
        this.userRepository = userRepository;
        this.scannerService = scannerService;
        this.auditLogService = auditLogService;
    }

    // Start quality scan
    public QualityScan startScan(Long dataSourceId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        DataSource dataSource = dataSourceRepository
                .findByIdAndUserId(dataSourceId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Data source not found"));

        if (dataSource.getType() != DataSourceType.CSV &&
                dataSource.getType() != DataSourceType.EXCEL) {

            throw new IllegalArgumentException(
                    "Quality scanning is currently supported only for CSV and Excel files"
            );
        }

        if (dataSource.getFilePath() == null ||
                dataSource.getFilePath().isBlank()) {

            throw new IllegalArgumentException(
                    "Uploaded file path is not available"
            );
        }

        QualityScan scan = new QualityScan();

        scan.setDataSource(dataSource);
        scan.setStatus(QualityScanStatus.PROCESSING);
        scan.setStartedAt(LocalDateTime.now());

        scan = qualityScanRepository.save(scan);

        auditLogService.logActivity(
                email,
                "QUALITY_SCAN_STARTED",
                "Started quality scan for data source: " + dataSource.getName(),
                "QUALITY_SCAN",
                scan.getId(),
                null
        );

        try {

            // Read uploaded file
            List<String[]> records;

            if (dataSource.getType() == DataSourceType.CSV) {

                records = scannerService.readCsvFile(
                        dataSource.getFilePath()
                );

            } else {

                records = scannerService.readExcelFile(
                        dataSource.getFilePath()
                );
            }

            if (records.isEmpty()) {
                throw new IllegalArgumentException(
                        "Uploaded file is empty"
                );
            }

            // Collect detected issues
            List<ScanIssue> issues = new ArrayList<>();

            issues.addAll(
                    scannerService.detectMissingValues(records)
            );

            issues.addAll(
                    scannerService.detectDuplicateRecords(records)
            );

            issues.addAll(
                    scannerService.detectExtraSpaces(records)
            );

            // Detect issues using column names
            String[] headers = records.get(0);

            for (String header : headers) {

                if (header == null) {
                    continue;
                }

                String column = header.trim().toLowerCase();

                if (column.contains("email")) {

                    issues.addAll(
                            scannerService.detectInvalidEmails(
                                    records, header
                            )
                    );
                }

                if (column.contains("date")) {

                    issues.addAll(
                            scannerService.detectInvalidDates(
                                    records, header
                            )
                    );
                }

                if (column.contains("number") ||
                        column.contains("amount") ||
                        column.contains("price") ||
                        column.contains("quantity") ||
                        column.contains("age") ||
                        column.contains("salary")) {

                    issues.addAll(
                            scannerService.detectInvalidNumbers(
                                    records, header
                            )
                    );
                }
            }

            // Save issues in database
            List<QualityIssue> qualityIssues = new ArrayList<>();

            Set<Integer> invalidRows = new HashSet<>();

            for (ScanIssue issue : issues) {

                QualityIssue qualityIssue = new QualityIssue();

                qualityIssue.setQualityScan(scan);
                qualityIssue.setIssueType(issue.issueType());
                qualityIssue.setDescription(issue.description());
                qualityIssue.setRowNumber(issue.rowNumber());
                qualityIssue.setColumnName(issue.columnName());
                qualityIssue.setOriginalValue(issue.originalValue());
                qualityIssue.setSeverity(issue.severity());

                qualityIssues.add(qualityIssue);

                if (issue.rowNumber() != null) {
                    invalidRows.add(issue.rowNumber());
                }
            }

            qualityIssueRepository.saveAll(qualityIssues);

            // Calculate scan statistics
            int totalRecords = records.size() - 1;
            int invalidRecords = invalidRows.size();
            int validRecords = Math.max(
                    0, totalRecords - invalidRecords
            );

            scan.setTotalRecords(totalRecords);
            scan.setTotalIssues(issues.size());
            scan.setInvalidRecords(invalidRecords);
            scan.setValidRecords(validRecords);

            scan.setStatus(QualityScanStatus.COMPLETED);
            scan.setCompletedAt(LocalDateTime.now());

            QualityScan savedScan = qualityScanRepository.save(scan);

            auditLogService.logActivity(
                    email,
                    "QUALITY_SCAN_COMPLETED",
                    "Quality scan completed. Total records: " + totalRecords
                            + ", valid records: " + validRecords
                            + ", invalid records: " + invalidRecords
                            + ", total issues: " + issues.size(),
                    "QUALITY_SCAN",
                    savedScan.getId(),
                    null
            );

            return savedScan;

        } catch (Exception exception) {

            scan.setStatus(QualityScanStatus.FAILED);
            scan.setCompletedAt(LocalDateTime.now());

            qualityScanRepository.save(scan);

            auditLogService.logActivity(
                    email,
                    "QUALITY_SCAN_FAILED",
                    "Quality scan failed for data source: "
                            + dataSource.getName()
                            + ". Reason: " + exception.getMessage(),
                    "QUALITY_SCAN",
                    scan.getId(),
                    null
            );

            throw new IllegalStateException(
                    "Quality scan failed: " + exception.getMessage(),
                    exception
            );
        }
    }

    // Get all quality scans for logged-in user
    public List<QualityScan> getAllScans(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return qualityScanRepository
                .findAllByDataSourceUserIdOrderByCreatedAtDesc(
                        user.getId()
                );
    }
}
