package com.dataguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.QuarantinedRecord;

public interface QuarantinedRecordRepository
        extends JpaRepository<QuarantinedRecord, Long> {

    List<QuarantinedRecord> findAllByCleaningJobId(Long cleaningJobId);

    long countByCleaningJobId(Long cleaningJobId);
}