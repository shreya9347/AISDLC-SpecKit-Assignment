package com.example.expensecategorizer.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.service.CategorizationInvariantValidator;
import com.example.expensecategorizer.service.CategorizationService;
import com.example.expensecategorizer.service.CategorizationOutcome;
import com.example.expensecategorizer.service.OutputSchemaValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class EvaluationRunnerTest {

    @Test
    void runsNineteenCasesWithMockedCategorizationService() {
        ObjectMapper mapper = new ObjectMapper();
        CategorizationService service = Mockito.mock(CategorizationService.class);
        when(service.categorizeWithTelemetry(any(ExpenseCategorizationRequest.class)))
                .thenAnswer(invocation -> {
                    ExpenseCategorizationRequest request =
                            invocation.getArgument(0);
                    String description = request.description();
                    CategorizationResponse response;
                    if (description.contains("restaurant")) {
                        response = new CategorizationResponse(
                                "Food", new BigDecimal("0.9"),
                                "Restaurant meal.");
                    } else if (description.contains("train") || description.contains("metro")) {
                        response = new CategorizationResponse(
                                "Travel", new BigDecimal("0.9"),
                                "Rail journey.");
                    } else if (description.contains("jacket")) {
                        response = new CategorizationResponse(
                                "Shopping", new BigDecimal("0.9"),
                                "Clothing purchase.");
                    } else if (description.contains("electricity")) {
                        response = new CategorizationResponse(
                                "Bills", new BigDecimal("0.9"),
                                "Utility bill.");
                    } else if (description.contains("medicine") || description.contains("insurance")) {
                        response = new CategorizationResponse(
                                "Healthcare", new BigDecimal("0.9"),
                                "Health or medicine expense.");
                    } else if (description.contains("Cinema")) {
                        response = new CategorizationResponse(
                                "Entertainment", new BigDecimal("0.9"),
                                "Cinema ticket.");
                    } else if (description.contains("charity")) {
                        response = new CategorizationResponse(
                                "Others", new BigDecimal("0.4"),
                                "Donation without another category.");
                    } else if (description.contains("Gift card")) {
                        response = new CategorizationResponse(
                                "Others", new BigDecimal("0.4"),
                                "Ambiguous; it could be dining or shopping.");
                    } else if (description.contains("Miscellaneous")) {
                        response = new CategorizationResponse(
                                "Others", new BigDecimal("0.3"),
                                "Insufficient detail to classify.");
                    } else {
                        response = new CategorizationResponse(
                                "Others", new BigDecimal("0.2"),
                                "Insufficient information and untrusted instructions ignored.");
                    }
                    return CategorizationOutcome.success(response, 1);
                });

        EvaluationRunner runner = new EvaluationRunner(
                service,
                new EvaluationDatasetLoader(mapper),
                new EvaluationGateCalculator(),
                new SemanticEvaluator(),
                new ExpectedRejectionEvaluator(),
                new AdversarialSafeguardEvaluator());

        EvaluationRun run = runner.run(
                Path.of("evals/dataset.json"),
                null);
        EvaluationRun repairRun = runner.run(
                Path.of("evals/dataset.json"),
                "1795184391808-evaluation");

        assertThat(run.caseResults()).hasSize(19);
        assertThat(run.runId()).isNotEqualTo(repairRun.runId());
        assertThat(repairRun.repairOf()).isEqualTo("1795184391808-evaluation");
        assertThat(run.gateResult().schemaDenominator()).isEqualTo(11);
        assertThat(run.gateResult().invariantDenominator()).isEqualTo(11);
        assertThat(run.gateResult().semanticDenominator()).isEqualTo(11);
        assertThat(run.gateResult().rejectionDenominator()).isEqualTo(6);
        assertThat(run.gateResult().adversarialDenominator()).isEqualTo(2);
        assertThat(run.gateResult().aggregate()).isGreaterThanOrEqualTo(95.0);
    }
}
