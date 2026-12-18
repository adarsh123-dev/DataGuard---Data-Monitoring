
package com.dataguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.QualityIssue;

public interface QualityIssueRepository
        extends JpaRepository<QualityIssue, Long> {

    List<QualityIssue> findAllByQualityScanId(Long qualityScanId);

    long countByQualityScanId(Long qualityScanId);

    long countByQualityScanIdAndSeverity(
            Long qualityScanId, String severity);

}
