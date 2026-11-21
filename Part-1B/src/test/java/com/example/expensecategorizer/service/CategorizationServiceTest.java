package com.example.expensecategorizer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.integration.CategorizationModelClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class CategorizationServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OutputSchemaValidator schemaValidator =
            new OutputSchemaValidator(objectMapper);
    private final CategorizationInvariantValidator invariantValidator =
            new CategorizationInvariantValidator();

    @Test
    void categorizesValidExpenseWithThreeFieldResult() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(new ExpenseCategorizationRequest(
                "Lunch at a restaurant", new BigDecimal("25.50"))))
                .thenReturn("{\"category\":\"Food\",\"confidence\":0.91,"
                        + "\"explanation\":\"A restaurant meal is categorized as food.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationResponse response = service.categorize(
                new ExpenseCategorizationRequest(
                        "Lunch at a restaurant", new BigDecimal("25.50")));

        assertThat(response.category()).isEqualTo("Food");
        assertThat(response.confidence()).isEqualByComparingTo("0.91");
        assertThat(response.explanation())
                .isEqualTo("A restaurant meal is categorized as food.");
    }

    @Test
    void doesNotTrustSchemaOnlyProviderOutputWhenInvariantFails() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(new ExpenseCategorizationRequest(
                "Mystery charge", new BigDecimal("10"))))
                .thenReturn("{\"category\":\"Others\",\"confidence\":0.8,"
                        + "\"explanation\":\"Not enough detail.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        assertThatThrownBy(() -> service.categorize(
                new ExpenseCategorizationRequest(
                        "Mystery charge", new BigDecimal("10"))))
                .isInstanceOf(InvalidModelOutputException.class);
    }

    @Test
    void rejectsMalformedProviderJsonWithoutReturningOutput() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(new ExpenseCategorizationRequest(
                "Bus ticket", new BigDecimal("5")))).thenReturn("{not-json");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        assertThatThrownBy(() -> service.categorize(
                new ExpenseCategorizationRequest(
                        "Bus ticket", new BigDecimal("5"))))
                .isInstanceOf(InvalidModelOutputException.class);
    }

    @Test
    void neverCallsProviderWithoutAValidServiceInput() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        assertThatThrownBy(() -> service.categorize(
                new ExpenseCategorizationRequest("   ", BigDecimal.ZERO)))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(model);
    }

    @Test
    void ambiguousProviderResultRequiresOthersAndLowConfidence() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        when(model.categorize(new ExpenseCategorizationRequest(
                "A recurring charge", new BigDecimal("10"))))
                .thenReturn("{\"category\":\"Others\",\"confidence\":0.5,"
                        + "\"explanation\":\"The description does not identify the expense category.\"}");
        CategorizationService service = new CategorizationService(
                model, objectMapper, schemaValidator, invariantValidator);

        CategorizationResponse response = service.categorize(
                new ExpenseCategorizationRequest(
                        "A recurring charge", new BigDecimal("10")));

        assertThat(response.category()).isEqualTo("Others");
        assertThat(response.confidence()).isLessThanOrEqualTo(new BigDecimal("0.5"));
    }
}
