package com.example.expensecategorizer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.integration.CategorizationModelClient;
import com.example.expensecategorizer.integration.ProviderConfigurationException;
import com.example.expensecategorizer.integration.ProviderTimeoutException;
import com.example.expensecategorizer.integration.ProviderUnavailableException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RetryPolicyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OutputSchemaValidator schemaValidator =
            new OutputSchemaValidator(objectMapper);
    private final CategorizationInvariantValidator invariantValidator =
            new CategorizationInvariantValidator();

    private final ExpenseCategorizationRequest request =
            new ExpenseCategorizationRequest("Train fare", new BigDecimal("20"));

    @Test
    void retriesSchemaInvalidOutputOnceThenSucceeds() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenReturn("{not-json")
                .thenReturn("{\"category\":\"Travel\",\"confidence\":0.9,"
                        + "\"explanation\":\"This is a train fare.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationResponse response = service.categorize(request);

        assertThat(response.category()).isEqualTo("Travel");
        verify(model, times(2)).categorize(request);
    }

    @Test
    void retriesTransientProviderFailureOnceThenSucceeds() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenThrow(new ProviderUnavailableException("temporary"))
                .thenReturn("{\"category\":\"Travel\",\"confidence\":0.9,"
                        + "\"explanation\":\"This is a train fare.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationResponse response = service.categorize(request);

        assertThat(response.category()).isEqualTo("Travel");
        verify(model, times(2)).categorize(request);
    }

    @Test
    void invariantViolationDoesNotRetry() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenReturn("{\"category\":\"Others\",\"confidence\":0.8,"
                        + "\"explanation\":\"Not enough detail.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        assertThatThrownBy(() -> service.categorize(request))
                .isInstanceOf(OutputInvariantException.class);
        verify(model, times(1)).categorize(request);
    }

    @Test
    void configurationFailureDoesNotRetry() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenThrow(new ProviderConfigurationException("missing key"));
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        assertThatThrownBy(() -> service.categorize(request))
                .isInstanceOf(ProviderConfigurationException.class);
        verify(model, times(1)).categorize(request);
    }

    @Test
    void exhaustsTransientFailureAfterAtMostTwoAttempts() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenThrow(new ProviderUnavailableException("temporary"));
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        assertThatThrownBy(() -> service.categorize(request))
                .isInstanceOf(ProviderUnavailableException.class);
        verify(model, times(2)).categorize(request);
    }

    @Test
    void configurationFailureTelemetryShowsNoRetryAndSafeCategory() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenThrow(new ProviderConfigurationException("missing key", 401));
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationOutcome outcome =
                service.categorizeWithTelemetry(request);

        assertThat(outcome.successful()).isFalse();
        assertThat(outcome.attemptCount()).isEqualTo(1);
        assertThat(outcome.retryCount()).isEqualTo(0);
        assertThat(outcome.failureCategory()).isEqualTo("configuration");
        assertThat(outcome.httpStatus()).isEqualTo(401);
        verify(model, times(1)).categorize(request);
    }

    @Test
    void invariantFailureTelemetryShowsNoRetry() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenReturn("{\"category\":\"Others\",\"confidence\":0.8,"
                        + "\"explanation\":\"Not enough detail.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationOutcome outcome =
                service.categorizeWithTelemetry(request);

        assertThat(outcome.successful()).isFalse();
        assertThat(outcome.attemptCount()).isEqualTo(1);
        assertThat(outcome.retryCount()).isEqualTo(0);
        assertThat(outcome.failureCategory()).isEqualTo("invariant-invalid");
        assertThat(outcome.httpStatus()).isNull();
        verify(model, times(1)).categorize(request);
    }

    @Test
    void twoTransientFailuresReportTwoAttemptsAndOneRetry() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenThrow(new ProviderUnavailableException("temporary", 503))
                .thenThrow(new ProviderTimeoutException("timeout", 504));
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationOutcome outcome =
                service.categorizeWithTelemetry(request);

        assertThat(outcome.successful()).isFalse();
        assertThat(outcome.attemptCount()).isEqualTo(2);
        assertThat(outcome.retryCount()).isEqualTo(1);
        assertThat(outcome.failureCategory()).isEqualTo("timeout");
        assertThat(outcome.httpStatus()).isEqualTo(504);
        verify(model, times(2)).categorize(request);
    }

    @Test
    void schemaInvalidOutputRetriesOnceAndReportsTwoAttempts() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(request))
                .thenReturn("{not-json")
                .thenReturn("{\"category\":\"Unknown\",\"confidence\":2,"
                        + "\"explanation\":\"bad\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationOutcome outcome =
                service.categorizeWithTelemetry(request);

        assertThat(outcome.successful()).isFalse();
        assertThat(outcome.attemptCount()).isEqualTo(2);
        assertThat(outcome.retryCount()).isEqualTo(1);
        assertThat(outcome.failureCategory()).isEqualTo("schema-invalid");
        assertThat(outcome.httpStatus()).isNull();
        verify(model, times(2)).categorize(request);
    }
}
