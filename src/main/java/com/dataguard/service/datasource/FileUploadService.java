
package com.dataguard.service.datasource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileUploadService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("csv", "xlsx", "xls");

    private final Path uploadDirectory;

    public FileUploadService(
            @Value("${app.datasource.upload-dir:uploads}")
            String uploadDirectory) {

        this.uploadDirectory = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();
    }

    public String uploadFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size must not exceed 10 MB"
            );
        }

        String originalFilename =
                StringUtils.cleanPath(file.getOriginalFilename());

        String extension = StringUtils.getFilenameExtension(
                originalFilename
        );

        if (extension == null ||
                !ALLOWED_EXTENSIONS.contains(extension.toLowerCase())) {

            throw new IllegalArgumentException(
                    "Only CSV, XLSX and XLS files are allowed"
            );
        }

        String storedFilename =
                UUID.randomUUID() + "." + extension.toLowerCase();

        try {
            Files.createDirectories(uploadDirectory);

            Path destination = uploadDirectory
                    .resolve(storedFilename)
                    .normalize();

            if (!destination.startsWith(uploadDirectory)) {
                throw new IllegalArgumentException("Invalid file path");
            }

            Files.copy(file.getInputStream(), destination);

            return destination.toString();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to store uploaded file",
                    exception
            );
        }
    }
}
