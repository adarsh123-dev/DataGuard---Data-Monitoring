
package com.dataguard.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.dataguard.dto.datasource.DataSourceRequest;
import com.dataguard.dto.datasource.DataSourceResponse;
import com.dataguard.dto.datasource.DataSourceTestResponse;

import com.dataguard.service.datasource.DataSourceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/data-sources")
public class DataSourceController {

    private final DataSourceService dataSourceService;

    public DataSourceController(DataSourceService dataSourceService) {
        this.dataSourceService = dataSourceService;
    }

    // Create MYSQL or REST API data source
    @PostMapping
    public ResponseEntity<DataSourceResponse> createDataSource(
            @Valid @RequestBody DataSourceRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        DataSourceResponse response =
                dataSourceService.createDataSource(
                        request, userDetails.getUsername());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Upload CSV or Excel file
    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DataSourceResponse> uploadFile(
            @RequestParam("name") String name,
            @RequestParam(value = "description", required = false)
            String description,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails userDetails) {

        DataSourceResponse response =
                dataSourceService.uploadFile(
                        name,
                        description,
                        file,
                        userDetails.getUsername());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all data sources
    @GetMapping
    public ResponseEntity<List<DataSourceResponse>> getAllDataSources(
            @AuthenticationPrincipal UserDetails userDetails) {

        return ResponseEntity.ok(
                dataSourceService.getAllDataSources(
                        userDetails.getUsername()));
    }

    // Get data source by ID
    @GetMapping("/{id}")
    public ResponseEntity<DataSourceResponse> getDataSource(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        return ResponseEntity.ok(
                dataSourceService.getDataSource(
                        id, userDetails.getUsername()));
    }

    // Test data source connection
    @PostMapping("/{id}/test")
    public ResponseEntity<DataSourceTestResponse> testDataSource(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        DataSourceTestResponse response =
                dataSourceService.testDataSource(
                        id, userDetails.getUsername());

        return ResponseEntity.ok(response);
    }

    // Delete data source
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDataSource(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        dataSourceService.deleteDataSource(
                id, userDetails.getUsername());

        return ResponseEntity.noContent().build();
    }
}
