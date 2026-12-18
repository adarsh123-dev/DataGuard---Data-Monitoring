
package com.dataguard.service.datasource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.springframework.stereotype.Service;

import com.dataguard.dto.datasource.DataSourceTestResponse;
import com.dataguard.entity.DataSource;

@Service
public class DatabaseConnectionService {

    private final CredentialEncryptionService encryptionService;

    public DatabaseConnectionService(
            CredentialEncryptionService encryptionService) {

        this.encryptionService = encryptionService;
    }

    public DataSourceTestResponse testConnection(DataSource dataSource) {

        if (dataSource == null ||
                dataSource.getConnectionUrl() == null ||
                dataSource.getConnectionUrl().isBlank() ||
                dataSource.getUsername() == null ||
                dataSource.getUsername().isBlank() ||
                dataSource.getEncryptedPassword() == null ||
                dataSource.getEncryptedPassword().isBlank()) {

            return new DataSourceTestResponse(
                    false,
                    "Database connection details are incomplete"
            );
        }

        try {
            String password = encryptionService.decrypt(
                    dataSource.getEncryptedPassword()
            );

            try (Connection connection = DriverManager.getConnection(
                    dataSource.getConnectionUrl(),
                    dataSource.getUsername(),
                    password
            )) {

                if (connection.isValid(5)) {
                    return new DataSourceTestResponse(
                            true,
                            "Database connection successful"
                    );
                }

                return new DataSourceTestResponse(
                        false,
                        "Database connection validation failed"
                );
            }

        } catch (SQLException | IllegalStateException exception) {

            return new DataSourceTestResponse(
                    false,
                    "Unable to connect to the external database. "
                            + "Check connection details and database availability."
            );
        }
    }
}
