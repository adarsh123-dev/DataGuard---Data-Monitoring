
package com.dataguard.service.datasource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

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
                isBlank(dataSource.getConnectionUrl()) ||
                isBlank(dataSource.getUsername()) ||
                isBlank(dataSource.getEncryptedPassword())) {

            return new DataSourceTestResponse(
                    false,
                    "Database connection details are incomplete"
            );
        }

        String connectionUrl = dataSource.getConnectionUrl().trim();

        // Allow only MySQL JDBC connections
        if (!connectionUrl.startsWith("jdbc:mysql://")) {

            return new DataSourceTestResponse(
                    false,
                    "Only MySQL JDBC connections are supported"
            );
        }

        try {

            String password = encryptionService.decrypt(
                    dataSource.getEncryptedPassword()
            );

            // Configure JDBC connection properties
            Properties properties = new Properties();

            properties.setProperty(
                    "user",
                    dataSource.getUsername()
            );

            properties.setProperty(
                    "password",
                    password
            );

            // Connection timeout: 5 seconds
            properties.setProperty(
                    "connectTimeout",
                    "5000"
            );

            // Socket timeout: 10 seconds
            properties.setProperty(
                    "socketTimeout",
                    "10000"
            );

            try (Connection connection =
                    DriverManager.getConnection(
                            connectionUrl,
                            properties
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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
