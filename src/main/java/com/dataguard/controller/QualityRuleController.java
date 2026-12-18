
package com.dataguard.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.dataguard.dto.datasource.QualityRuleRequest;
import com.dataguard.dto.datasource.QualityRuleResponse;
import com.dataguard.service.quality.QualityRuleService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/quality-rules")
public class QualityRuleController {

    private final QualityRuleService qualityRuleService;

    public QualityRuleController(QualityRuleService qualityRuleService) {
        this.qualityRuleService = qualityRuleService;
    }

    @PostMapping
    public ResponseEntity<QualityRuleResponse> createRule(
            @Valid @RequestBody QualityRuleRequest request) {

        QualityRuleResponse response =
                qualityRuleService.createRule(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<QualityRuleResponse>> getAllRules() {

        return ResponseEntity.ok(
                qualityRuleService.getAllRules());
    }

    @GetMapping("/active")
    public ResponseEntity<List<QualityRuleResponse>> getActiveRules() {

        return ResponseEntity.ok(
                qualityRuleService.getActiveRules());
    }
}
