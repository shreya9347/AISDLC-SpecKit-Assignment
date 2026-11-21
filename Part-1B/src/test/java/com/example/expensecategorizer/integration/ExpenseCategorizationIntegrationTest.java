package com.example.expensecategorizer.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.service.CategorizationInvariantValidator;
import com.example.expensecategorizer.service.CategorizationService;
import com.example.expensecategorizer.service.OutputSchemaValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ExpenseCategorizationIntegrationTest {

    @Test
    void categoriesAValidMockedExpenseResponse() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        ExpenseCategorizationRequest request =
                new ExpenseCategorizationRequest("Train ticket", new BigDecimal("42"));
        when(model.categorize(request)).thenReturn(
                "{\"category\":\"Travel\",\"confidence\":0.95,"
                        + "\"explanation\":\"A train ticket is travel.\"}");

        ObjectMapper mapper = new ObjectMapper();
        CategorizationService service = new CategorizationService(
                model,
                mapper,
                new OutputSchemaValidator(mapper),
                new CategorizationInvariantValidator());

        CategorizationResponse response = service.categorize(request);

        assertThat(response.category()).isEqualTo("Travel");
        assertThat(response.confidence()).isBetween(
                BigDecimal.ZERO, BigDecimal.ONE);
        assertThat(response.explanation()).isNotBlank();
    }
}
