package com.dataguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dataguard.entity.QualityScan;

public interface QualityScanRepository extends JpaRepository<QualityScan, Long> {

    List<QualityScan> findAllByDataSourceId(Long dataSourceId);

    Optional<QualityScan> findByIdAndDataSourceUserId(Long id, Long userId);

    List<QualityScan> findAllByDataSourceUserIdOrderByCreatedAtDesc(Long userId);

    long countByDataSourceUserId(Long userId);

    @Query("""
            SELECT COALESCE(SUM(q.totalRecords), 0)
            FROM QualityScan q
            WHERE q.dataSource.user.id = :userId
            """)
    Long getTotalRecordsByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT COALESCE(SUM(q.validRecords), 0)
            FROM QualityScan q
            WHERE q.dataSource.user.id = :userId
            """)
    Long getTotalValidRecordsByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT COALESCE(SUM(q.invalidRecords), 0)
            FROM QualityScan q
            WHERE q.dataSource.user.id = :userId
            """)
    Long getTotalInvalidRecordsByUserId(@Param("userId") Long userId);
}