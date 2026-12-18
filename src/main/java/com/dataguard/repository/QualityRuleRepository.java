
package com.dataguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.QualityRule;

public interface QualityRuleRepository
        extends JpaRepository<QualityRule, Long> {

    List<QualityRule> findAllByEnabledTrue();

    Optional<QualityRule> findByRuleNameIgnoreCase(String ruleName);

    boolean existsByRuleNameIgnoreCase(String ruleName);

}
