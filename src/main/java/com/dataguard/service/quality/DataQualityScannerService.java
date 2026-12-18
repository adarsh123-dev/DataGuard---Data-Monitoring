
package com.dataguard.service.quality;

import java.io.BufferedReader;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;

@Service
public class DataQualityScannerService {

    private final DataFormatter dataFormatter;

    public DataQualityScannerService() {
        this.dataFormatter = new DataFormatter();
    }

    // Read Excel file
    public List<String[]> readExcelFile(String filePath) {

        List<String[]> records = new ArrayList<>();

        try (InputStream inputStream =
                     Files.newInputStream(Path.of(filePath));
             Workbook workbook =
                     WorkbookFactory.create(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {

                int lastCell = row.getLastCellNum();

                if (lastCell < 0) {
                    continue;
                }

                String[] record = new String[lastCell];

                for (int i = 0; i < lastCell; i++) {

                    Cell cell = row.getCell(
                            i,
                            Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
                    );

                    record[i] = cell == null
                            ? ""
                            : dataFormatter.formatCellValue(cell);
                }

                records.add(record);
            }

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to read Excel file", exception
            );
        }

        return records;
    }

    // Read CSV file
    public List<String[]> readCsvFile(String filePath) {

        List<String[]> records = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                Path.of(filePath),
                StandardCharsets.UTF_8)) {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] values = line.split(",", -1);

                records.add(values);
            }

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to read CSV file", exception
            );
        }

        return records;
    }

    // Detect missing values
    public List<ScanIssue> detectMissingValues(
            List<String[]> records) {

        List<ScanIssue> issues = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            return issues;
        }

        String[] headers = records.get(0);

        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {

            String[] row = records.get(rowIndex);

            for (int columnIndex = 0;
                 columnIndex < headers.length;
                 columnIndex++) {

                String value = columnIndex < row.length
                        ? row[columnIndex]
                        : "";

                if (value == null || value.isBlank()) {

                    issues.add(new ScanIssue(
                            "MISSING_VALUE",
                            "Missing value found in column: "
                                    + headers[columnIndex],
                            rowIndex + 1,
                            headers[columnIndex],
                            value,
                            "HIGH"
                    ));
                }
            }
        }

        return issues;
    }

    // Detect duplicate records
    public List<ScanIssue> detectDuplicateRecords(
            List<String[]> records) {

        List<ScanIssue> issues = new ArrayList<>();

        if (records == null || records.size() <= 1) {
            return issues;
        }

        Set<String> uniqueRecords = new HashSet<>();

        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {

            String[] row = records.get(rowIndex);

            String recordKey = Arrays.toString(row);

            if (!uniqueRecords.add(recordKey)) {

                issues.add(new ScanIssue(
                        "DUPLICATE_RECORD",
                        "Duplicate record found",
                        rowIndex + 1,
                        null,
                        recordKey,
                        "MEDIUM"
                ));
            }
        }

        return issues;
    }

    // Detect invalid email addresses
    public List<ScanIssue> detectInvalidEmails(
            List<String[]> records,
            String emailColumnName) {

        List<ScanIssue> issues = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            return issues;
        }

        String[] headers = records.get(0);

        int emailColumnIndex = -1;

        for (int i = 0; i < headers.length; i++) {

            if (headers[i] != null &&
                    headers[i].trim().equalsIgnoreCase(emailColumnName)) {

                emailColumnIndex = i;
                break;
            }
        }

        if (emailColumnIndex == -1) {

            throw new IllegalArgumentException(
                    "Email column not found: " + emailColumnName
            );
        }

        Pattern emailPattern = Pattern.compile(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        );

        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {

            String[] row = records.get(rowIndex);

            String email = emailColumnIndex < row.length
                    ? row[emailColumnIndex]
                    : "";

            if (email == null ||
                    !emailPattern.matcher(email.trim()).matches()) {

                issues.add(new ScanIssue(
                        "INVALID_EMAIL",
                        "Invalid email address found",
                        rowIndex + 1,
                        emailColumnName,
                        email,
                        "HIGH"
                ));
            }
        }

        return issues;
    }

    // Detect invalid dates
    public List<ScanIssue> detectInvalidDates(
            List<String[]> records,
            String dateColumnName) {

        List<ScanIssue> issues = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            return issues;
        }

        String[] headers = records.get(0);

        int dateColumnIndex = -1;

        for (int i = 0; i < headers.length; i++) {

            if (headers[i] != null &&
                    headers[i].trim().equalsIgnoreCase(dateColumnName)) {

                dateColumnIndex = i;
                break;
            }
        }

        if (dateColumnIndex == -1) {

            throw new IllegalArgumentException(
                    "Date column not found: " + dateColumnName
            );
        }

        List<DateTimeFormatter> dateFormats = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("dd-MM-uuuu")
                        .withLocale(Locale.ENGLISH),
                DateTimeFormatter.ofPattern("MM/dd/uuuu")
                        .withLocale(Locale.ENGLISH),
                DateTimeFormatter.ofPattern("dd/MM/uuuu")
                        .withLocale(Locale.ENGLISH)
        );

        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {

            String[] row = records.get(rowIndex);

            String dateValue = dateColumnIndex < row.length
                    ? row[dateColumnIndex]
                    : "";

            boolean validDate = false;

            if (dateValue != null && !dateValue.isBlank()) {

                for (DateTimeFormatter formatter : dateFormats) {

                    try {

                        LocalDate.parse(dateValue.trim(), formatter);
                        validDate = true;
                        break;

                    } catch (DateTimeParseException ignored) {
                        // Try next date format
                    }
                }
            }

            if (!validDate) {

                issues.add(new ScanIssue(
                        "INVALID_DATE",
                        "Invalid date found",
                        rowIndex + 1,
                        dateColumnName,
                        dateValue,
                        "HIGH"
                ));
            }
        }

        return issues;
    }

    // Detect invalid numbers
    public List<ScanIssue> detectInvalidNumbers(
            List<String[]> records,
            String numberColumnName) {

        List<ScanIssue> issues = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            return issues;
        }

        String[] headers = records.get(0);

        int numberColumnIndex = -1;

        for (int i = 0; i < headers.length; i++) {

            if (headers[i] != null &&
                    headers[i].trim().equalsIgnoreCase(numberColumnName)) {

                numberColumnIndex = i;
                break;
            }
        }

        if (numberColumnIndex == -1) {

            throw new IllegalArgumentException(
                    "Number column not found: " + numberColumnName
            );
        }

        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {

            String[] row = records.get(rowIndex);

            String numberValue = numberColumnIndex < row.length
                    ? row[numberColumnIndex]
                    : "";

            try {

                if (numberValue == null || numberValue.isBlank()) {
                    continue;
                }

                double number = Double.parseDouble(numberValue.trim());

                if (!Double.isFinite(number)) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException exception) {

                issues.add(new ScanIssue(
                        "INVALID_NUMBER",
                        "Invalid number found",
                        rowIndex + 1,
                        numberColumnName,
                        numberValue,
                        "HIGH"
                ));
            }
        }

        return issues;
    }

    // Detect leading and trailing extra spaces
    public List<ScanIssue> detectExtraSpaces(
            List<String[]> records) {

        List<ScanIssue> issues = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            return issues;
        }

        String[] headers = records.get(0);

        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {

            String[] row = records.get(rowIndex);

            for (int columnIndex = 0;
                 columnIndex < headers.length;
                 columnIndex++) {

                if (columnIndex >= row.length) {
                    continue;
                }

                String value = row[columnIndex];

                if (value != null && !value.equals(value.trim())) {

                    issues.add(new ScanIssue(
                            "EXTRA_SPACES",
                            "Leading or trailing spaces found",
                            rowIndex + 1,
                            headers[columnIndex],
                            value,
                            "LOW"
                    ));
                }
            }
        }

        return issues;
    }
}
