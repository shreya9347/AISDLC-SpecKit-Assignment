package com.example.expensesplitter.controller;

import com.example.expensesplitter.dto.SplitResponse;
import com.example.expensesplitter.dto.SplitShareResponse;
import com.example.expensesplitter.exception.ExpenseSplitValidationException;
import com.example.expensesplitter.exception.GlobalExceptionHandler;
import com.example.expensesplitter.service.ExpenseSplitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseSplitController.class)
@Import(GlobalExceptionHandler.class)
class ExpenseSplitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseSplitService service;

    @Test
    void returnsEqualSplitAsJsonWithTwoFractionalDigits() throws Exception {
        when(service.splitEqual(any())).thenReturn(response("100.00", "equal",
                share("A", "33.34"), share("B", "33.33"), share("C", "33.33")));

        String body = mockMvc.perform(post("/api/split/equal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":100.00,"participants":[
                                  {"participantId":"A"},
                                  {"participantId":"B"},
                                  {"participantId":"C"}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.method").value("equal"))
                .andExpect(jsonPath("$.shares.length()").value(3))
                .andReturn()
                .getResponse()
                .getContentAsString();

        org.assertj.core.api.Assertions.assertThat(body)
                .contains("\"amount\":100.00")
                .contains("\"amount\":33.34")
                .contains("\"amount\":33.33")
                .contains("\"totalAllocated\":100.00");
    }

    @Test
    void returnsPercentageSplitAndValidationProblem() throws Exception {
        when(service.splitByPercentage(any())).thenReturn(response("1000.00", "percentage",
                share("A", "600.00"), share("B", "400.00")));

        String body = mockMvc.perform(post("/api/split/percentage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":1000.00,"participants":[
                                  {"participantId":"A","percentage":60},
                                  {"participantId":"B","percentage":40}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.method").value("percentage"))
                .andExpect(jsonPath("$.shares[0].participantId").value("A"))
                .andExpect(jsonPath("$.shares[1].amount").value(400.0))
                .andReturn()
                .getResponse()
                .getContentAsString();
        org.assertj.core.api.Assertions.assertThat(body)
                .contains("\"amount\":1000.00")
                .contains("\"amount\":600.00")
                .contains("\"amount\":400.00")
                .contains("\"totalAllocated\":1000.00");

        when(service.splitByPercentage(any())).thenThrow(new ExpenseSplitValidationException(
                "INVALID_PERCENTAGES", "Percentages must total exactly 100.", "participants"));

        mockMvc.perform(post("/api/split/percentage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":1000.00,"participants":[
                                  {"participantId":"A","percentage":50},
                                  {"participantId":"B","percentage":40}
                                ]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_PERCENTAGES"))
                .andExpect(jsonPath("$.field").value("participants"));
    }

    @Test
    void rejectsMissingRequiredFieldsWithHttp400() throws Exception {
        assertBadRequest("""
                {"participants":[{"participantId":"A"}]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.00}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.00,"participants":[{}]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"participants":[{"participantId":"A","percentage":100}]}
                """, "/api/split/percentage");
        assertBadRequest("""
                {"amount":1.00}
                """, "/api/split/percentage");
        assertBadRequest("""
                {"amount":1.00,"participants":[{"participantId":"A"}]}
                """, "/api/split/percentage");
        assertBadRequest("""
                {"amount":1.00,"participants":[{"percentage":100}]}
                """, "/api/split/percentage");
    }

    @Test
    void rejectsNullParticipantEntriesWithHttp400() throws Exception {
        assertBadRequest("""
                {"amount":1.00,"participants":[null]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.00,"participants":[null]}
                """, "/api/split/percentage");
    }

    @Test
    void acceptsScaleTwoAmountAndRejectsTrailingThirdFractionDigit() throws Exception {
        when(service.splitEqual(any())).thenAnswer(invocation ->
                new ExpenseSplitService().splitEqual(invocation.getArgument(0)));
        when(service.splitByPercentage(any())).thenAnswer(invocation ->
                new ExpenseSplitService().splitByPercentage(invocation.getArgument(0)));

        mockMvc.perform(post("/api/split/equal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":1.23,"participants":[{"participantId":"A"}]}
                                """))
                .andExpect(status().isOk());

        assertBadRequest("""
                {"amount":1.230,"participants":[{"participantId":"A"}]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.230,"participants":[
                  {"participantId":"A","percentage":100}
                ]}
                """, "/api/split/percentage");
    }

    @Test
    void rejectsInvalidAmountsParticipantsAndPercentageRanges() throws Exception {
        assertBadRequest("""
                {"amount":0,"participants":[{"participantId":"A"}]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":-1,"participants":[{"participantId":"A"}]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.00,"participants":[]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.00,"participants":[{"participantId":"  "}]}
                """, "/api/split/equal");
        assertBadRequest("""
                {"amount":1.00,"participants":[
                  {"participantId":"A","percentage":-1},
                  {"participantId":"B","percentage":101}
                ]}
                """, "/api/split/percentage");
    }

    @Test
    void rejectsDuplicateIdsAndAcceptsIdsThatDifferOnlyByCase() throws Exception {
        doThrow(new ExpenseSplitValidationException(
                "DUPLICATE_PARTICIPANT_ID", "Participant IDs must be unique.", "participants"))
                .when(service).splitEqual(any());
        assertBadRequest("""
                {"amount":1.00,"participants":[
                  {"participantId":"Alice"},
                  {"participantId":"Alice"}
                ]}
                """, "/api/split/equal");

        doReturn(response("1.00", "equal", share("Alice", "0.50"), share("alice", "0.50")))
                .when(service).splitEqual(any());
        mockMvc.perform(post("/api/split/equal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":1.00,"participants":[
                                  {"participantId":"Alice"},
                                  {"participantId":"alice"}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shares.length()").value(2));
    }

    @Test
    void returnsFourHundredForInvalidJsonAndFourOhFourAndFourOhFiveForRoutingErrors()
            throws Exception {
        assertBadRequest("{", "/api/split/equal");

        mockMvc.perform(post("/api/not-a-route")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/split/equal"))
                .andExpect(status().isMethodNotAllowed());
    }

    private void assertBadRequest(String body, String path) throws Exception {
        mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    private static SplitResponse response(
            String amount, String method, SplitShareResponse... shares) {
        return new SplitResponse(
                new BigDecimal(amount),
                method,
                List.of(shares),
                new BigDecimal(amount));
    }

    private static SplitShareResponse share(String id, String amount) {
        return new SplitShareResponse(id, new BigDecimal(amount));
    }
}
