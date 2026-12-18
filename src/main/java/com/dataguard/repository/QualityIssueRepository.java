package com.dataguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dataguard.entity.QualityIssue;

public interface QualityIssueRepository extends JpaRepository<QualityIssue, Long> {

    List<QualityIssue> findAllByQualityScanId(Long qualityScanId);

    long countByQualityScanId(Long qualityScanId);

    long countByQualityScanIdAndSeverity(Long qualityScanId, String severity);

    @Query("""
            SELECT COUNT(i)
            FROM QualityIssue i
            WHERE i.qualityScan.dataSource.user.id = :userId
            """)
    Long getTotalIssuesByUserId(@Param("userId") Long userId);
}