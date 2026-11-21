package com.example.expensecategorizer.integration;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "categorizer.provider")
public record ProviderProperties(
        String model,
        String baseUrl,
        String apiVersion,
        Duration timeout,
        Duration retryDelay) {
}
