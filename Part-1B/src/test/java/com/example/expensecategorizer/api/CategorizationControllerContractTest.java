package com.example.expensecategorizer.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.integration.ProviderTimeoutException;
import com.example.expensecategorizer.integration.ProviderUnavailableException;
import com.example.expensecategorizer.service.CategorizationService;
import com.example.expensecategorizer.service.InvalidModelOutputException;
import com.example.expensecategorizer.service.OutputInvariantException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

@WebMvcTest(CategorizationController.class)
class CategorizationControllerContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CategorizationService categorizationService;

    @Test
    void returnsExactThreeFieldContract() throws Exception {
        when(categorizationService.categorize(any(ExpenseCategorizationRequest.class)))
                .thenReturn(new CategorizationResponse(
                        "Food",
                        new BigDecimal("0.91"),
                        "A restaurant meal is categorized as food."));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Lunch at a restaurant","amount":25.50}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Food"))
                .andExpect(jsonPath("$.confidence").value(0.91))
                .andExpect(jsonPath("$.explanation")
                        .value("A restaurant meal is categorized as food."));
    }

    @Test
    void rejectsBlankDescriptionBeforeTheServiceCall() throws Exception {
        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"   ","amount":25.50}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsNonPositiveAmountBeforeTheServiceCall() throws Exception {
        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Lunch","amount":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void mapsInvalidModelOutputToStructured502() throws Exception {
        when(categorizationService.categorize(any(ExpenseCategorizationRequest.class)))
                .thenThrow(new InvalidModelOutputException("invalid model output"));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Lunch","amount":25.50}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.code").value("MODEL_OUTPUT_INVALID"));
    }

    @Test
    void mapsInvariantViolationToStructured502() throws Exception {
        when(categorizationService.categorize(any(ExpenseCategorizationRequest.class)))
                .thenThrow(new OutputInvariantException("invalid invariant"));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Lunch","amount":25.50}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.code").value("MODEL_INVARIANT_VIOLATION"));
    }

    @Test
    void mapsProviderUnavailableToStructured503() throws Exception {
        when(categorizationService.categorize(any(ExpenseCategorizationRequest.class)))
                .thenThrow(new ProviderUnavailableException("provider unavailable"));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Lunch","amount":25.50}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.code").value("MODEL_PROVIDER_UNAVAILABLE"));
    }

    @Test
    void mapsProviderTimeoutToStructured504() throws Exception {
        when(categorizationService.categorize(any(ExpenseCategorizationRequest.class)))
                .thenThrow(new ProviderTimeoutException("provider timeout"));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Lunch","amount":25.50}
                                """))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.status").value(504))
                .andExpect(jsonPath("$.code").value("MODEL_PROVIDER_TIMEOUT"));
    }
}
