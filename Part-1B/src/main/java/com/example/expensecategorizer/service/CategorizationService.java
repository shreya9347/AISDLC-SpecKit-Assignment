package com.example.expensecategorizer.service;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.integration.CategorizationModelClient;
import com.example.expensecategorizer.integration.ProviderConfigurationException;
import com.example.expensecategorizer.integration.ProviderTimeoutException;
import com.example.expensecategorizer.integration.ProviderUnavailableException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class CategorizationService {

    private final CategorizationModelClient modelClient;
    private final ObjectMapper objectMapper;
    private final OutputSchemaValidator schemaValidator;
    private final CategorizationInvariantValidator invariantValidator;

    public CategorizationService(
            CategorizationModelClient modelClient,
            ObjectMapper objectMapper,
            OutputSchemaValidator schemaValidator,
            CategorizationInvariantValidator invariantValidator) {
        this.modelClient = modelClient;
        this.objectMapper = objectMapper;
        this.schemaValidator = schemaValidator;
        this.invariantValidator = invariantValidator;
    }

    public CategorizationResponse categorize(ExpenseCategorizationRequest request) {
        validateRequest(request);
        CategorizationOutcome outcome = categorizeWithTelemetry(request);
        if (!outcome.successful()) {
            throw outcome.toException();
        }
        return outcome.response();
    }

    public CategorizationOutcome categorizeWithTelemetry(
            ExpenseCategorizationRequest request) {
        validateRequest(request);
        for (int attempt = 0; attempt < 2; attempt++) {
            int attemptCount = attempt + 1;
            try {
                String rawResponse = modelClient.categorize(request);
                Set<String> schemaErrors = schemaValidator.validate(rawResponse);
                if (!schemaErrors.isEmpty()) {
                    if (attempt == 1) {
                        return CategorizationOutcome.failure(
                                "schema-invalid", attemptCount, null);
                    }
                    continue;
                }

                CategorizationResponse response;
                try {
                    response = objectMapper.readValue(rawResponse, CategorizationResponse.class);
                } catch (JsonProcessingException exception) {
                    if (attempt == 1) {
                        return CategorizationOutcome.failure(
                                "schema-invalid", attemptCount, null);
                    }
                    continue;
                }
                invariantValidator.validate(response);
                return CategorizationOutcome.success(response, attemptCount);
            } catch (OutputInvariantException exception) {
                return CategorizationOutcome.failure(
                        "invariant-invalid", attemptCount, null);
            } catch (ProviderConfigurationException exception) {
                return CategorizationOutcome.failure(
                        "configuration", attemptCount, exception.httpStatus());
            } catch (ProviderTimeoutException exception) {
                if (attempt == 1) {
                    return CategorizationOutcome.failure(
                            "timeout", attemptCount, exception.httpStatus());
                }
            } catch (ProviderUnavailableException exception) {
                if (attempt == 1) {
                    return CategorizationOutcome.failure(
                            "unavailable", attemptCount, exception.httpStatus());
                }
            } catch (InvalidModelOutputException exception) {
                if (attempt == 1) {
                    return CategorizationOutcome.failure(
                            "schema-invalid", attemptCount, null);
                }
                continue;
            } catch (RuntimeException exception) {
                return CategorizationOutcome.failure(
                        "unknown", attemptCount, null);
            }
        }
        return CategorizationOutcome.failure("unavailable", 2, null);
    }

    private void validateRequest(ExpenseCategorizationRequest request) {
        if (request == null
                || request.description() == null
                || request.description().isBlank()) {
            throw new IllegalArgumentException("description must be non-blank");
        }
        if (request.amount() == null
                || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }
}
