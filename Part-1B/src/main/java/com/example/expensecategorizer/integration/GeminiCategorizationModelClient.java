
package com.example.expensecategorizer.integration;

import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.google.genai.Client;
import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import java.net.SocketTimeoutException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GeminiCategorizationModelClient implements CategorizationModelClient {

    private final ProviderProperties properties;
    private final String apiKey;

    public GeminiCategorizationModelClient(
            ProviderProperties properties,
            @Value("${GOOGLE_API_KEY:}") String apiKey) {
        this.properties = properties;
        this.apiKey = apiKey;
    }

    @Override
    public String categorize(ExpenseCategorizationRequest request) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ProviderConfigurationException(
                    "GOOGLE_API_KEY is not configured");
        }
        if (properties.model() == null || properties.model().isBlank()) {
            throw new ProviderConfigurationException(
                    "categorizer.provider.model is not configured");
        }

        HttpOptions.Builder httpBuilder = HttpOptions.builder()
                .timeout(milliseconds(properties.timeout()))
                .retryOptions(HttpRetryOptions.builder().attempts(1).build());

        if (properties.baseUrl() != null && !properties.baseUrl().isBlank()) {
            httpBuilder.baseUrl(properties.baseUrl());
        }
        if (properties.apiVersion() != null && !properties.apiVersion().isBlank()) {
            httpBuilder.apiVersion(properties.apiVersion());
        }

        GenerateContentConfig config = GenerateContentConfig.builder()
                .responseMimeType("application/json")
                .build();

        try (Client client = Client.builder()
                .apiKey(apiKey)
                .httpOptions(httpBuilder.build())
                .build()) {

            GenerateContentResponse response = client.models.generateContent(
                    properties.model(),
                    GeminiPromptBuilder.build(request),
                    config);

            return response.text();

        } catch (ApiException exception) {
            int status = exception.code();

            if (status == 401 || status == 403 || status == 400) {
                throw new ProviderConfigurationException(
                        "Provider rejected request or configuration", status);
            }
            if (status == 408 || status == 504) {
                throw new ProviderTimeoutException(
                        "Provider request timed out", status);
            }
            if (status == 429 || status >= 500) {
                throw new ProviderUnavailableException(
                        "Provider temporarily unavailable", status);
            }

            throw exception;

        } catch (GenAiIOException exception) {
            Throwable cause = exception;
            while (cause != null) {
                if (cause instanceof SocketTimeoutException) {
                    throw new ProviderTimeoutException(
                            "Provider request timed out");
                }
                cause = cause.getCause();
            }

            throw new ProviderUnavailableException(
                    "Provider I/O failure");
        }
    }

    private static Integer milliseconds(Duration duration) {
        if (duration == null) {
            return 20_000;
        }
        long millis = duration.toMillis();
        if (millis > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return Math.toIntExact(millis);
    }
}