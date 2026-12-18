package com.dataguard.service;

import org.springframework.stereotype.Service;

import com.dataguard.dto.common.DashboardResponse;
import com.dataguard.entity.User;
import com.dataguard.repository.DataSourceRepository;
import com.dataguard.repository.QualityIssueRepository;
import com.dataguard.repository.QualityScanRepository;
import com.dataguard.repository.UserRepository;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final DataSourceRepository dataSourceRepository;
    private final QualityScanRepository qualityScanRepository;
    private final QualityIssueRepository qualityIssueRepository;

    public DashboardService(
            UserRepository userRepository,
            DataSourceRepository dataSourceRepository,
            QualityScanRepository qualityScanRepository,
            QualityIssueRepository qualityIssueRepository) {

        this.userRepository = userRepository;
        this.dataSourceRepository = dataSourceRepository;
        this.qualityScanRepository = qualityScanRepository;
        this.qualityIssueRepository = qualityIssueRepository;
    }

    public DashboardResponse getDashboardStatistics(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Long userId = user.getId();

        Long totalDataSources = dataSourceRepository.countByUserId(userId);

        Long totalScans = qualityScanRepository.countByDataSourceUserId(userId);

        Long totalRecords = qualityScanRepository.getTotalRecordsByUserId(userId);

        Long totalValidRecords = qualityScanRepository.getTotalValidRecordsByUserId(userId);

        Long totalInvalidRecords = qualityScanRepository.getTotalInvalidRecordsByUserId(userId);

        Long totalIssues = qualityIssueRepository.getTotalIssuesByUserId(userId);

        return new DashboardResponse(
                totalDataSources,
                totalScans,
                totalRecords,
                totalValidRecords,
                totalInvalidRecords,
                totalIssues
        );
    }
}