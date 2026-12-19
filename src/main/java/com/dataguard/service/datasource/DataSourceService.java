
package com.dataguard.service.datasource;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.dataguard.dto.datasource.DataSourceRequest;
import com.dataguard.dto.datasource.DataSourceResponse;
import com.dataguard.dto.datasource.DataSourceTestResponse;

import com.dataguard.entity.ApiAuthType;
import com.dataguard.entity.DataSource;
import com.dataguard.entity.DataSourceStatus;
import com.dataguard.entity.DataSourceType;
import com.dataguard.entity.User;

import com.dataguard.exception.DataSourceNotFoundException;

import com.dataguard.repository.DataSourceRepository;
import com.dataguard.repository.UserRepository;

import com.dataguard.service.audit.AuditLogService;

@Service
@Transactional
public class DataSourceService {

    private final DataSourceRepository dataSourceRepository;
    private final UserRepository userRepository;
    private final FileUploadService fileUploadService;
    private final CredentialEncryptionService encryptionService;
    private final DatabaseConnectionService databaseConnectionService;
    private final ApiConnectionService apiConnectionService;
    private final AuditLogService auditLogService;

    public DataSourceService(
            DataSourceRepository dataSourceRepository,
            UserRepository userRepository,
            FileUploadService fileUploadService,
            CredentialEncryptionService encryptionService,
            DatabaseConnectionService databaseConnectionService,
            ApiConnectionService apiConnectionService,
            AuditLogService auditLogService) {

        this.dataSourceRepository = dataSourceRepository;
        this.userRepository = userRepository;
        this.fileUploadService = fileUploadService;
        this.encryptionService = encryptionService;
        this.databaseConnectionService = databaseConnectionService;
        this.apiConnectionService = apiConnectionService;
        this.auditLogService = auditLogService;
    }

    // Create MySQL or REST API data source
    public DataSourceResponse createDataSource(
            DataSourceRequest request, String email) {

        User user = getUser(email);

        validateName(request.name());

        String name = request.name().trim();

        if (dataSourceRepository.existsByNameAndUserId(
                name, user.getId())) {

            throw new IllegalArgumentException(
                    "A data source with this name already exists");
        }

        DataSource dataSource = new DataSource();

        dataSource.setName(name);
        dataSource.setType(request.type());
        dataSource.setDescription(request.description());
        dataSource.setUser(user);
        dataSource.setStatus(DataSourceStatus.INACTIVE);

        if (request.type() == DataSourceType.MYSQL) {

            if (isBlank(request.connectionUrl())
                    || isBlank(request.username())
                    || isBlank(request.password())) {

                throw new IllegalArgumentException(
                        "Database connection details are required");
            }

            dataSource.setConnectionUrl(request.connectionUrl().trim());
            dataSource.setUsername(request.username().trim());

            dataSource.setEncryptedPassword(
                    encryptionService.encrypt(request.password()));

        } else if (request.type() == DataSourceType.REST_API) {

            if (isBlank(request.apiEndpoint())) {

                throw new IllegalArgumentException(
                        "API endpoint is required");
            }

            dataSource.setApiEndpoint(request.apiEndpoint().trim());

            ApiAuthType authType = request.apiAuthType();

            if (authType == null) {
                authType = ApiAuthType.NONE;
            }

            dataSource.setApiAuthType(authType);

            switch (authType) {

                case NONE:
                    break;

                case API_KEY:

                    if (isBlank(request.apiAuthKey())
                            || isBlank(request.apiAuthValue())) {

                        throw new IllegalArgumentException(
                                "API key name and value are required");
                    }

                    if (request.apiAuthKey().length() > 255) {

                        throw new IllegalArgumentException(
                                "API key header name cannot exceed 255 characters");
                    }

                    dataSource.setApiAuthKey(
                            request.apiAuthKey().trim());

                    dataSource.setEncryptedApiAuthValue(
                            encryptionService.encrypt(
                                    request.apiAuthValue()));

                    break;

                case BEARER_TOKEN:

                    if (isBlank(request.apiAuthValue())) {

                        throw new IllegalArgumentException(
                                "Bearer token is required");
                    }

                    dataSource.setEncryptedApiAuthValue(
                            encryptionService.encrypt(
                                    request.apiAuthValue()));

                    break;

                default:
                    throw new IllegalArgumentException(
                            "Unsupported API authentication type");
            }

        } else {

            throw new IllegalArgumentException(
                    "Use the file upload endpoint for CSV and Excel sources");
        }

        DataSource savedDataSource =
                dataSourceRepository.save(dataSource);

        auditLogService.logActivity(
                email,
                "DATA_SOURCE_CREATED",
                "Created " + savedDataSource.getType()
                        + " data source: " + savedDataSource.getName(),
                "DATA_SOURCE",
                savedDataSource.getId(),
                null
        );

        return mapToResponse(savedDataSource);
    }

    // Upload CSV or Excel file
    public DataSourceResponse uploadFile(
            String name,
            String description,
            MultipartFile file,
            String email) {

        User user = getUser(email);

        validateName(name);

        String trimmedName = name.trim();

        if (dataSourceRepository.existsByNameAndUserId(
                trimmedName, user.getId())) {

            throw new IllegalArgumentException(
                    "A data source with this name already exists");
        }

        if (file == null || file.isEmpty()) {

            throw new IllegalArgumentException(
                    "Please select a file to upload");
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null
                || !originalFilename.contains(".")) {

            throw new IllegalArgumentException("Invalid file name");
        }

        String extension = originalFilename.substring(
                originalFilename.lastIndexOf('.') + 1)
                .toLowerCase();

        DataSourceType type;

        if (extension.equals("csv")) {

            type = DataSourceType.CSV;

        } else if (extension.equals("xlsx")
                || extension.equals("xls")) {

            type = DataSourceType.EXCEL;

        } else {

            throw new IllegalArgumentException(
                    "Only CSV and Excel files are supported");
        }

        String filePath = fileUploadService.uploadFile(file);

        DataSource dataSource = new DataSource();

        dataSource.setName(trimmedName);
        dataSource.setType(type);
        dataSource.setDescription(description);
        dataSource.setFilePath(filePath);
        dataSource.setUser(user);
        dataSource.setStatus(DataSourceStatus.INACTIVE);

        DataSource savedDataSource =
                dataSourceRepository.save(dataSource);

        auditLogService.logActivity(
                email,
                "DATA_SOURCE_UPLOADED",
                "Uploaded " + type + " data source: "
                        + savedDataSource.getName(),
                "DATA_SOURCE",
                savedDataSource.getId(),
                null
        );

        return mapToResponse(savedDataSource);
    }

    // Get all data sources of logged-in user
    @Transactional(readOnly = true)
    public List<DataSourceResponse> getAllDataSources(String email) {

        User user = getUser(email);

        return dataSourceRepository.findAllByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get a single data source
    @Transactional(readOnly = true)
    public DataSourceResponse getDataSource(Long id, String email) {

        User user = getUser(email);

        DataSource dataSource =
                getOwnedDataSource(id, user.getId());

        return mapToResponse(dataSource);
    }

    // Delete data source
    public void deleteDataSource(Long id, String email) {

        User user = getUser(email);

        DataSource dataSource =
                getOwnedDataSource(id, user.getId());

        Long dataSourceId = dataSource.getId();
        String dataSourceName = dataSource.getName();

        dataSourceRepository.delete(dataSource);

        auditLogService.logActivity(
                email,
                "DATA_SOURCE_DELETED",
                "Deleted data source: " + dataSourceName,
                "DATA_SOURCE",
                dataSourceId,
                null
        );
    }

    // Test external database or REST API connection
    public DataSourceTestResponse testDataSource(
            Long id, String email) {

        User user = getUser(email);

        DataSource dataSource =
                getOwnedDataSource(id, user.getId());

        DataSourceTestResponse response;

        if (dataSource.getType() == DataSourceType.MYSQL) {

            response = databaseConnectionService.testConnection(dataSource);

        } else if (dataSource.getType() == DataSourceType.REST_API) {

            response = apiConnectionService.testConnection(dataSource);

        } else {

            throw new IllegalArgumentException(
                    "Connection testing is not supported for uploaded files");
        }

        if (response.success()) {

            dataSource.setStatus(DataSourceStatus.ACTIVE);

        } else {

            dataSource.setStatus(DataSourceStatus.FAILED);
        }

        dataSourceRepository.save(dataSource);

        auditLogService.logActivity(
                email,
                response.success()
                        ? "DATA_SOURCE_CONNECTION_SUCCESS"
                        : "DATA_SOURCE_CONNECTION_FAILED",
                "Connection test for data source: "
                        + dataSource.getName()
                        + " - "
                        + (response.success() ? "Successful" : "Failed"),
                "DATA_SOURCE",
                dataSource.getId(),
                null
        );

        return response;
    }

    // Find user using email
    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
    }

    // Find data source belonging to logged-in user
    private DataSource getOwnedDataSource(Long id, Long userId) {

        return dataSourceRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() ->
                        new DataSourceNotFoundException(
                                "Data source not found with id: " + id));
    }

    // Validate source name
    private void validateName(String name) {

        if (isBlank(name)) {

            throw new IllegalArgumentException(
                    "Data source name is required");
        }

        if (name.trim().length() > 150) {

            throw new IllegalArgumentException(
                    "Data source name cannot exceed 150 characters");
        }
    }

    // Check null or blank values
    private boolean isBlank(String value) {

        return value == null || value.isBlank();
    }

    // Convert entity into response DTO
    private DataSourceResponse mapToResponse(DataSource dataSource) {

        return new DataSourceResponse(
                dataSource.getId(),
                dataSource.getName(),
                dataSource.getType(),
                dataSource.getStatus(),
                dataSource.getDescription(),
                null,
                null,
                null,
                null,
                dataSource.getApiAuthType(),
                dataSource.getApiAuthKey(),
                dataSource.getCreatedAt(),
                dataSource.getUpdatedAt()
        );
    }
}
