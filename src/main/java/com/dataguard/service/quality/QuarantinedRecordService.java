package com.dataguard.service.quality;

import java.util.List;

import org.springframework.stereotype.Service;

import com.dataguard.entity.CleaningJob;
import com.dataguard.entity.QuarantinedRecord;
import com.dataguard.entity.User;
import com.dataguard.repository.CleaningJobRepository;
import com.dataguard.repository.QuarantinedRecordRepository;
import com.dataguard.repository.UserRepository;

@Service
public class QuarantinedRecordService {

    private final QuarantinedRecordRepository quarantinedRecordRepository;
    private final CleaningJobRepository cleaningJobRepository;
    private final UserRepository userRepository;

    public QuarantinedRecordService(
            QuarantinedRecordRepository quarantinedRecordRepository,
            CleaningJobRepository cleaningJobRepository,
            UserRepository userRepository) {

        this.quarantinedRecordRepository = quarantinedRecordRepository;
        this.cleaningJobRepository = cleaningJobRepository;
        this.userRepository = userRepository;
    }

    public List<QuarantinedRecord> getQuarantinedRecords(
            Long cleaningJobId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        CleaningJob job = cleaningJobRepository
                .findByIdAndQualityScanDataSourceUserId(
                        cleaningJobId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Cleaning job not found"));

        return quarantinedRecordRepository
                .findAllByCleaningJobId(job.getId());
    }
}