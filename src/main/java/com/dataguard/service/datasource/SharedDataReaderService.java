
package com.dataguard.service.datasource;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.springframework.stereotype.Service;

import com.dataguard.entity.DataSource;

@Service
public class SharedDataReaderService {

    private final DataFormatter formatter = new DataFormatter();

    // Main method to read different data source types
    public List<String[]> readData(DataSource dataSource) {

        if (dataSource == null) {
            throw new IllegalArgumentException("Data source is required");
        }

        return switch (dataSource.getType()) {

            case CSV -> readCsv(dataSource.getFilePath());

            case EXCEL -> readExcel(dataSource.getFilePath());

            case MYSQL, REST_API -> throw new UnsupportedOperationException(
                    "This data source type will be supported in the next steps");
        };
    }

    // Read CSV file using Apache Commons CSV
    private List<String[]> readCsv(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("CSV file path is missing");
        }

        List<String[]> records = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                    Path.of(filePath), StandardCharsets.UTF_8);

             CSVParser parser = CSVFormat.DEFAULT.parse(reader)) {

            for (CSVRecord record : parser) {

                String[] values = new String[record.size()];

                for (int i = 0; i < record.size(); i++) {
                    values[i] = record.get(i);
                }

                records.add(values);
            }

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to read CSV file", exception);
        }

        return records;
    }

    // Read all worksheets from Excel file
    private List<String[]> readExcel(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Excel file path is missing");
        }

        List<String[]> records = new ArrayList<>();
        List<String> expectedHeaders = null;

        try (FileInputStream inputStream = new FileInputStream(filePath);
             Workbook workbook = WorkbookFactory.create(inputStream)) {

            for (int sheetIndex = 0;
                    sheetIndex < workbook.getNumberOfSheets();
                    sheetIndex++) {

                Sheet sheet = workbook.getSheetAt(sheetIndex);

                if (sheet.getPhysicalNumberOfRows() == 0) {
                    continue;
                }

                List<String[]> sheetRecords = new ArrayList<>();

                for (Row row : sheet) {

                    int lastCell = row.getLastCellNum();

                    if (lastCell <= 0) {
                        continue;
                    }

                    String[] values = new String[lastCell];

                    for (int column = 0; column < lastCell; column++) {

                        Cell cell = row.getCell(
                                column,
                                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);

                        values[column] = cell == null
                                ? ""
                                : formatter.formatCellValue(cell);
                    }

                    sheetRecords.add(values);
                }

                if (sheetRecords.isEmpty()) {
                    continue;
                }

                List<String> currentHeaders =
                        Arrays.asList(sheetRecords.get(0));

                if (expectedHeaders == null) {

                    expectedHeaders = new ArrayList<>(currentHeaders);

                    records.add(sheetRecords.get(0));

                } else if (!expectedHeaders.equals(currentHeaders)) {

                    throw new IllegalArgumentException(
                            "Excel worksheets must have identical column headers. "
                            + "Mismatch found in worksheet: "
                            + sheet.getSheetName());
                }

                // Add data rows without repeating worksheet headers
                records.addAll(
                        sheetRecords.subList(1, sheetRecords.size()));
            }

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to read Excel file", exception);
        }

        return records;
    }
}
