package com.dataguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.CleaningJob;

public interface CleaningJobRepository extends JpaRepository<CleaningJob, Long> {

    List<CleaningJob> findAllByQualityScanId(Long qualityScanId);

    Optional<CleaningJob> findByIdAndQualityScanDataSourceUserId(
            Long id, Long userId);

    List<CleaningJob> findAllByQualityScanDataSourceUserIdOrderByCreatedAtDesc(
            Long userId);
}