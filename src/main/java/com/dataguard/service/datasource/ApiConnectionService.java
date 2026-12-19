package com.dataguard.service.datasource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.dataguard.dto.datasource.DataSourceTestResponse;
import com.dataguard.entity.ApiAuthType;
import com.dataguard.entity.DataSource;

@Service
public class ApiConnectionService {

    private final HttpClient httpClient;
    private final CredentialEncryptionService encryptionService;

    // Valid HTTP header-name characters (RFC token characters)
    private static final Pattern HEADER_NAME_PATTERN =
            Pattern.compile("[!#$%&'*+.^_`|~0-9A-Za-z-]+");

    // Headers that should not be overridden by a custom API key
    private static final Set<String> RESTRICTED_HEADERS = Set.of(
            "host",
            "content-length",
            "connection",
            "transfer-encoding",
            "authorization",
            "proxy-authorization"
    );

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
                isBlank(dataSource.getApiEndpoint())) {

            return new DataSourceTestResponse(
                    false,
                    "API endpoint is required"
            );
        }

        try {

            // Parse and validate endpoint
            URI uri = URI.create(dataSource.getApiEndpoint().trim());

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getHost().isBlank()
                    || uri.getUserInfo() != null
                    || uri.getFragment() != null
                    || uri.getPort() > 65535
                    || uri.getPort() == 0) {

                return new DataSourceTestResponse(
                        false,
                        "Only valid HTTPS API endpoints are allowed"
                );
            }

            // Build HTTP request
            HttpRequest.Builder requestBuilder =
                    HttpRequest.newBuilder()
                            .uri(uri)
                            .timeout(Duration.ofSeconds(10))
                            .header("Accept", "application/json");

            // Determine authentication type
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

                    if (isBlank(apiKeyName) ||
                            isBlank(encryptedApiKey)) {

                        return new DataSourceTestResponse(
                                false,
                                "API key name and value are required"
                        );
                    }

                    String headerName = apiKeyName.trim();

                    // Validate header name
                    if (!HEADER_NAME_PATTERN.matcher(headerName).matches()
                            || RESTRICTED_HEADERS.contains(
                                    headerName.toLowerCase())) {

                        return new DataSourceTestResponse(
                                false,
                                "Invalid or restricted API key header name"
                        );
                    }

                    String apiKey =
                            encryptionService.decrypt(encryptedApiKey);

                    if (isBlank(apiKey)) {

                        return new DataSourceTestResponse(
                                false,
                                "API key is invalid"
                        );
                    }

                    requestBuilder.header(headerName, apiKey);
                    break;

                case BEARER_TOKEN:

                    String encryptedToken =
                            dataSource.getEncryptedApiAuthValue();

                    if (isBlank(encryptedToken)) {

                        return new DataSourceTestResponse(
                                false,
                                "Bearer token is required"
                        );
                    }

                    String token =
                            encryptionService.decrypt(encryptedToken);

                    if (isBlank(token)) {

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
                    "Unable to connect to the API endpoint. "
                            + "Please verify the endpoint and authentication details."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}