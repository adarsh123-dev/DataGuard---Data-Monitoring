package com.dataguard.service.quality;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

import com.dataguard.entity.CleaningJob;
import com.dataguard.entity.User;
import com.dataguard.repository.CleaningJobRepository;
import com.dataguard.repository.UserRepository;

@Service
public class CleanedFileService {

    private final CleaningJobRepository cleaningJobRepository;
    private final UserRepository userRepository;

    public CleanedFileService(
            CleaningJobRepository cleaningJobRepository,
            UserRepository userRepository) {

        this.cleaningJobRepository = cleaningJobRepository;
        this.userRepository = userRepository;
    }

    public Resource downloadCleanedFile(Long cleaningJobId, String email)
            throws IOException {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        CleaningJob job = cleaningJobRepository
                .findByIdAndQualityScanDataSourceUserId(
                        cleaningJobId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Cleaning job not found"));

        if (job.getCleanedFilePath() == null
                || job.getCleanedFilePath().isBlank()) {
            throw new IllegalStateException(
                    "Cleaned file is not available");
        }

        if (!job.getStatus().name().equals("COMPLETED")) {
            throw new IllegalStateException(
                    "Cleaning job is not completed");
        }

        Path filePath = Paths.get(job.getCleanedFilePath())
                .toAbsolutePath()
                .normalize();

        if (!Files.isRegularFile(filePath) || !Files.isReadable(filePath)) {
            throw new IllegalStateException(
                    "Cleaned file does not exist or cannot be read");
        }

        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists() || !resource.isReadable()) {
            throw new IllegalStateException(
                    "Unable to read cleaned file");
        }

        return resource;
    }
}