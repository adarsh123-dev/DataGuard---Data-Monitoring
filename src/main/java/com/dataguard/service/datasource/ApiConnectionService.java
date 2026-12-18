
package com.dataguard.service.datasource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.stereotype.Service;

import com.dataguard.dto.datasource.DataSourceTestResponse;
import com.dataguard.entity.DataSource;

@Service
public class ApiConnectionService {

    private final HttpClient httpClient;

    public ApiConnectionService() {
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

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {

                return new DataSourceTestResponse(
                        false,
                        "Only valid HTTPS API endpoints are allowed"
                );
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(10))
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
                    "Unable to connect to the API endpoint"
            );
        }
    }
}
