
package com.dataguard.service.quality;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.dataguard.dto.datasource.QualityIssueResponse;
import com.dataguard.dto.datasource.QualityScanDetailResponse;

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
import com.dataguard.service.datasource.SharedDataReaderService;

@Service
public class QualityScanService {

    private final DataSourceRepository dataSourceRepository;
    private final QualityScanRepository qualityScanRepository;
    private final QualityIssueRepository qualityIssueRepository;
    private final UserRepository userRepository;
    private final DataQualityScannerService scannerService;
    private final SharedDataReaderService sharedDataReaderService;
    private final AuditLogService auditLogService;

    public QualityScanService(
            DataSourceRepository dataSourceRepository,
            QualityScanRepository qualityScanRepository,
            QualityIssueRepository qualityIssueRepository,
            UserRepository userRepository,
            DataQualityScannerService scannerService,
            SharedDataReaderService sharedDataReaderService,
            AuditLogService auditLogService) {

        this.dataSourceRepository = dataSourceRepository;
        this.qualityScanRepository = qualityScanRepository;
        this.qualityIssueRepository = qualityIssueRepository;
        this.userRepository = userRepository;
        this.scannerService = scannerService;
        this.sharedDataReaderService = sharedDataReaderService;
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

            // Read data using the shared data reader
            List<String[]> records =
                    sharedDataReaderService.readData(dataSource);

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

            // Detect column-specific issues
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

            // Save quality issues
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

            // Calculate statistics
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

    // Get individual quality scan details
    public QualityScanDetailResponse getScanDetails(
            Long scanId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        QualityScan scan = qualityScanRepository
                .findByIdAndDataSourceUserId(scanId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Quality scan not found"));

        List<QualityIssueResponse> issues = qualityIssueRepository
                .findAllByQualityScanId(scanId)
                .stream()
                .map(issue -> new QualityIssueResponse(
                        issue.getId(),
                        scanId,
                        issue.getIssueType(),
                        issue.getDescription(),
                        issue.getRowNumber(),
                        issue.getColumnName(),
                        issue.getOriginalValue(),
                        issue.getSeverity(),
                        issue.getCreatedAt()
                ))
                .toList();

        int totalRecords = scan.getTotalRecords() == null
                ? 0 : scan.getTotalRecords();

        int validRecords = scan.getValidRecords() == null
                ? 0 : scan.getValidRecords();

        double qualityScore = totalRecords == 0
                ? 0.0
                : (validRecords * 100.0) / totalRecords;

        return new QualityScanDetailResponse(
                scan.getId(),
                scan.getDataSource().getId(),
                scan.getStatus(),
                scan.getTotalRecords(),
                scan.getValidRecords(),
                scan.getInvalidRecords(),
                scan.getTotalIssues(),
                Math.round(qualityScore * 100.0) / 100.0,
                scan.getStartedAt(),
                scan.getCompletedAt(),
                scan.getCreatedAt(),
                issues
        );
    }
}
