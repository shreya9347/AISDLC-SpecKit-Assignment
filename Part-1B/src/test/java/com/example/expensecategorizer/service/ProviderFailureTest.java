package com.example.expensecategorizer.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.integration.CategorizationModelClient;
import com.example.expensecategorizer.integration.ProviderTimeoutException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ProviderFailureTest {

    @Test
    void retriesTimeoutOnceAndThenThrowsTimeout() {
        CategorizationModelClient model = Mockito.mock(CategorizationModelClient.class);
        ExpenseCategorizationRequest request =
                new ExpenseCategorizationRequest("Coffee", new BigDecimal("5"));
        when(model.categorize(request))
                .thenThrow(new ProviderTimeoutException("timeout"));
        ObjectMapper mapper = new ObjectMapper();
        CategorizationService service = new CategorizationService(
                model,
                mapper,
                new OutputSchemaValidator(mapper),
                new CategorizationInvariantValidator());

        assertThatThrownBy(() -> service.categorize(request))
                .isInstanceOf(ProviderTimeoutException.class);
        verify(model, times(2)).categorize(request);
    }
}
