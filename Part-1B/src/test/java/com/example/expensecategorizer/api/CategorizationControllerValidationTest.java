package com.example.expensecategorizer.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.example.expensecategorizer.service.CategorizationService;

@WebMvcTest(CategorizationController.class)
class CategorizationControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CategorizationService categorizationService;

    @Test
    void rejectsMissingDescription() throws Exception {
        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsMissingAndMalformedAmount() throws Exception {
        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Coffee\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Coffee\",\"amount\":\"many\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void rejectsZeroNegativeAndWhitespaceDescription() throws Exception {
        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"  \",\"amount\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/expenses/categorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Coffee\",\"amount\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
