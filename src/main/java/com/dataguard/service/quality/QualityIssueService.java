
package com.dataguard.service.quality;

import java.util.List;

import org.springframework.stereotype.Service;

import com.dataguard.entity.QualityIssue;
import com.dataguard.entity.QualityScan;
import com.dataguard.entity.User;

import com.dataguard.repository.QualityIssueRepository;
import com.dataguard.repository.QualityScanRepository;
import com.dataguard.repository.UserRepository;

@Service
public class QualityIssueService {

    private final QualityIssueRepository qualityIssueRepository;
    private final QualityScanRepository qualityScanRepository;
    private final UserRepository userRepository;

    public QualityIssueService(
            QualityIssueRepository qualityIssueRepository,
            QualityScanRepository qualityScanRepository,
            UserRepository userRepository) {

        this.qualityIssueRepository = qualityIssueRepository;
        this.qualityScanRepository = qualityScanRepository;
        this.userRepository = userRepository;
    }

    // Get all issues belonging to a user's scan
    public List<QualityIssue> getIssuesByScanId(
            Long scanId,
            String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        QualityScan scan = qualityScanRepository
                .findByIdAndDataSourceUserId(scanId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Quality scan not found"));

        return qualityIssueRepository
                .findAllByQualityScanId(scan.getId());
    }
}
