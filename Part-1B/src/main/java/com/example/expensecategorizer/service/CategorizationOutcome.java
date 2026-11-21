package com.example.expensecategorizer.service;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.integration.ProviderConfigurationException;
import com.example.expensecategorizer.integration.ProviderTimeoutException;
import com.example.expensecategorizer.integration.ProviderUnavailableException;

public record CategorizationOutcome(
        CategorizationResponse response,
        int attemptCount,
        int retryCount,
        String failureCategory,
        Integer httpStatus) {

    public static CategorizationOutcome success(
            CategorizationResponse response,
            int attemptCount) {
        return new CategorizationOutcome(
                response,
                attemptCount,
                Math.max(0, attemptCount - 1),
                null,
                null);
    }

    public static CategorizationOutcome failure(
            String failureCategory,
            int attemptCount,
            Integer httpStatus) {
        return new CategorizationOutcome(
                null,
                attemptCount,
                Math.max(0, attemptCount - 1),
                failureCategory,
                httpStatus);
    }

    public boolean successful() {
        return response != null;
    }

    public RuntimeException toException() {
        if ("configuration".equals(failureCategory)) {
            return new ProviderConfigurationException(
                    "The AI provider is not configured", httpStatus);
        }
        if ("timeout".equals(failureCategory)) {
            return new ProviderTimeoutException(
                    "The AI provider timed out", httpStatus);
        }
        if ("unavailable".equals(failureCategory)) {
            return new ProviderUnavailableException(
                    "The AI provider is unavailable", httpStatus);
        }
        if ("schema-invalid".equals(failureCategory)) {
            return new InvalidModelOutputException(
                    "Model response does not satisfy the output schema");
        }
        if ("invariant-invalid".equals(failureCategory)) {
            return new OutputInvariantException(
                    "Model response violates an independent invariant");
        }
        return new ProviderUnavailableException(
                "The AI provider returned an unknown failure", httpStatus);
    }
}
