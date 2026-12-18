
package com.dataguard.service.quality;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dataguard.dto.datasource.QualityRuleRequest;
import com.dataguard.dto.datasource.QualityRuleResponse;
import com.dataguard.entity.QualityRule;
import com.dataguard.repository.QualityRuleRepository;

@Service
public class QualityRuleService {

    private final QualityRuleRepository qualityRuleRepository;

    public QualityRuleService(QualityRuleRepository qualityRuleRepository) {
        this.qualityRuleRepository = qualityRuleRepository;
    }

    @Transactional
    public QualityRuleResponse createRule(QualityRuleRequest request) {

        if (qualityRuleRepository.existsByRuleNameIgnoreCase(
                request.ruleName().trim())) {
            throw new IllegalArgumentException(
                    "A quality rule with this name already exists");
        }

        String severity = request.severity().trim().toUpperCase();

        if (!List.of("LOW", "MEDIUM", "HIGH").contains(severity)) {
            throw new IllegalArgumentException(
                    "Severity must be LOW, MEDIUM, or HIGH");
        }

        QualityRule rule = new QualityRule();

        rule.setRuleName(request.ruleName().trim());
        rule.setRuleType(request.ruleType().trim().toUpperCase());
        rule.setDescription(request.description());
        rule.setSeverity(severity);
        rule.setEnabled(true);

        QualityRule savedRule = qualityRuleRepository.save(rule);

        return mapToResponse(savedRule);
    }

    @Transactional(readOnly = true)
    public List<QualityRuleResponse> getAllRules() {

        return qualityRuleRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<QualityRuleResponse> getActiveRules() {

        return qualityRuleRepository.findAllByEnabledTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private QualityRuleResponse mapToResponse(QualityRule rule) {

        return new QualityRuleResponse(
                rule.getId(),
                rule.getRuleName(),
                rule.getRuleType(),
                rule.getDescription(),
                rule.getEnabled(),
                rule.getSeverity(),
                rule.getCreatedAt(),
                rule.getUpdatedAt()
        );
    }
}
