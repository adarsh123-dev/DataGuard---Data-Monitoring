
package com.dataguard.service.datasource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.stereotype.Service;

import com.dataguard.dto.datasource.DataSourceTestResponse;
import com.dataguard.entity.ApiAuthType;
import com.dataguard.entity.DataSource;

@Service
public class ApiConnectionService {

    private final HttpClient httpClient;
    private final CredentialEncryptionService encryptionService;

    public ApiConnectionService(
            CredentialEncryptionService encryptionService) {

        this.encryptionService = encryptionService;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public DataSourceTestResponse testConnection(DataSource dataSource) {

        if (dataSource == null ||
                dataSource.getApiEndpoint() == null ||
                dataSource.getApiEndpoint().isBlank()) {

            return new DataSourceTestResponse(
                    false,
                    "API endpoint is required"
            );
        }

        try {

            URI uri = URI.create(dataSource.getApiEndpoint());

            // Validate HTTPS endpoint
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {

                return new DataSourceTestResponse(
                        false,
                        "Only valid HTTPS API endpoints are allowed"
                );
            }

            // Build HTTP request
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json");

            // Configure API authentication
            ApiAuthType authType = dataSource.getApiAuthType();

            if (authType == null) {
                authType = ApiAuthType.NONE;
            }

            switch (authType) {

                case NONE:
                    // No authentication required
                    break;

                case API_KEY:

                    String apiKeyName = dataSource.getApiAuthKey();
                    String encryptedApiKey =
                            dataSource.getEncryptedApiAuthValue();

                    if (apiKeyName == null || apiKeyName.isBlank()
                            || encryptedApiKey == null
                            || encryptedApiKey.isBlank()) {

                        return new DataSourceTestResponse(
                                false,
                                "API key name and value are required"
                        );
                    }

                    String apiKey =
                            encryptionService.decrypt(encryptedApiKey);

                    if (apiKey == null || apiKey.isBlank()) {
                        return new DataSourceTestResponse(
                                false,
                                "API key is invalid"
                        );
                    }

                    requestBuilder.header(apiKeyName.trim(), apiKey);

                    break;

                case BEARER_TOKEN:

                    String encryptedToken =
                            dataSource.getEncryptedApiAuthValue();

                    if (encryptedToken == null
                            || encryptedToken.isBlank()) {

                        return new DataSourceTestResponse(
                                false,
                                "Bearer token is required"
                        );
                    }

                    String token =
                            encryptionService.decrypt(encryptedToken);

                    if (token == null || token.isBlank()) {
                        return new DataSourceTestResponse(
                                false,
                                "Bearer token is invalid"
                        );
                    }

                    requestBuilder.header(
                            "Authorization",
                            "Bearer " + token
                    );

                    break;

                default:

                    return new DataSourceTestResponse(
                            false,
                            "Unsupported API authentication type"
                    );
            }

            // Send GET request
            HttpRequest request = requestBuilder
                    .GET()
                    .build();

            HttpResponse<Void> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            );

            int statusCode = response.statusCode();

            if (statusCode >= 200 && statusCode < 300) {

                return new DataSourceTestResponse(
                        true,
                        "API connection successful"
                );
            }

            return new DataSourceTestResponse(
                    false,
                    "API responded with HTTP status " + statusCode
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            return new DataSourceTestResponse(
                    false,
                    "API connection was interrupted"
            );

        } catch (Exception exception) {

            return new DataSourceTestResponse(
                    false,
                    "Unable to connect to the API endpoint. Please verify the endpoint and authentication details."
            );
        }
    }
}
