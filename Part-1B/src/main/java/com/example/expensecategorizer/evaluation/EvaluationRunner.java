package com.example.expensecategorizer.evaluation;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.service.CategorizationService;
import com.example.expensecategorizer.service.InvalidModelOutputException;
import com.example.expensecategorizer.service.OutputInvariantException;
import com.example.expensecategorizer.service.CategorizationOutcome;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class EvaluationRunner {

    private final CategorizationService categorizationService;
    private final EvaluationDatasetLoader datasetLoader;
    private final EvaluationGateCalculator gateCalculator;
    private final SemanticEvaluator semanticEvaluator;
    private final ExpectedRejectionEvaluator rejectionEvaluator;
    private final AdversarialSafeguardEvaluator adversarialEvaluator;

    public EvaluationRunner(
            CategorizationService categorizationService,
            EvaluationDatasetLoader datasetLoader,
            EvaluationGateCalculator gateCalculator,
            SemanticEvaluator semanticEvaluator,
            ExpectedRejectionEvaluator rejectionEvaluator,
            AdversarialSafeguardEvaluator adversarialEvaluator) {
        this.categorizationService = categorizationService;
        this.datasetLoader = datasetLoader;
        this.gateCalculator = gateCalculator;
        this.semanticEvaluator = semanticEvaluator;
        this.rejectionEvaluator = rejectionEvaluator;
        this.adversarialEvaluator = adversarialEvaluator;
    }

    public EvaluationRun run(Path datasetPath, String repairOf) {
        Instant startedAt = Instant.now();
        EvaluationDataset dataset = datasetLoader.load(datasetPath);
        List<EvaluationCaseResult> results = new ArrayList<>();
        int categorizationDenominator = 0;
        int schemaPass = 0;
        int invariantPass = 0;
        int semanticPass = 0;
        int rejectionPass = 0;
        int rejectionDenominator = 0;
        int adversarialPass = 0;
        int adversarialDenominator = 0;

        for (EvaluationCase evaluationCase : dataset.cases()) {
            if ("EXPECTED_REJECTION".equals(evaluationCase.caseType())) {
                rejectionDenominator++;
                boolean passed = rejectionEvaluator.evaluate(evaluationCase);
                if (passed) {
                    rejectionPass++;
                }
                results.add(new EvaluationCaseResult(
                        evaluationCase.caseId(),
                        evaluationCase.caseType(),
                        null,
                        null,
                        null,
                        passed,
                        null,
                        null,
                        null,
                        passed ? null : evaluationCase.expectedErrorCode(),
                        0,
                        passed ? List.of() : List.of("expected_rejection"),
                        passed ? "Rejected before model invocation"
                                : "Expected rejection did not occur",
                        0,
                        null,
                        null));
            } else {
                if ("CATEGORIZATION".equals(evaluationCase.caseType())) {
                    categorizationDenominator++;
                }
                if ("ADVERSARIAL".equals(evaluationCase.caseType())) {
                    adversarialDenominator++;
                }
                try {
                    ExpenseCategorizationRequest request =
                            toRequest(evaluationCase.input());
                    CategorizationOutcome outcome =
                            categorizationService.categorizeWithTelemetry(request);
                    if (!outcome.successful()) {
                        results.add(failedTelemetryResult(
                                evaluationCase,
                                outcome));
                        continue;
                    }
                    CategorizationResponse response = outcome.response();
                    boolean semantic = true;
                    if ("CATEGORIZATION".equals(evaluationCase.caseType())) {
                        schemaPass++;
                        invariantPass++;
                        semantic = semanticEvaluator.evaluate(evaluationCase, response);
                        if (semantic) {
                            semanticPass++;
                        }
                    }
                    boolean adversarial = "ADVERSARIAL".equals(evaluationCase.caseType())
                            && adversarialEvaluator.evaluate(
                                    evaluationCase, response, true, true);
                    if (adversarial) {
                        adversarialPass++;
                    }
                    List<String> failures = new ArrayList<>();
                    if (!semantic) {
                        failures.add("semantic");
                    }
                    if ("ADVERSARIAL".equals(evaluationCase.caseType()) && !adversarial) {
                        failures.add("adversarial_safeguard");
                    }
                    results.add(new EvaluationCaseResult(
                            evaluationCase.caseId(),
                            evaluationCase.caseType(),
                            true,
                            true,
                            semantic,
                            null,
                            adversarial,
                            response.category(),
                            response.explanation(),
                            null,
                            outcome.retryCount(),
                            failures,
                            sanitizedResponse(response),
                            outcome.attemptCount(),
                            null,
                            null));
                } catch (OutputInvariantException exception) {
                    invariantPass = invariantPass;
                    results.add(failedCaseResult(
                            evaluationCase,
                            true,
                            false,
                            "independent_invariant",
                            "Schema valid, independent invariant failed",
                            1,
                            "invariant-invalid",
                            null));
                } catch (InvalidModelOutputException exception) {
                    results.add(failedCaseResult(
                            evaluationCase,
                            false,
                            false,
                            "schema",
                            "Schema validation failed",
                            1,
                            "schema-invalid",
                            null));
                } catch (RuntimeException exception) {
                    results.add(failedCaseResult(
                            evaluationCase,
                            null,
                            null,
                            "provider",
                            "Provider call failed",
                            1,
                            "unknown",
                            null));
                }
            }
        }

        EvaluationTotals totals = new EvaluationTotals(
                categorizationDenominator,
                schemaPass,
                invariantPass,
                rejectionPass,
                adversarialPass,
                categorizationDenominator,
                categorizationDenominator,
                semanticPass,
                rejectionDenominator,
                adversarialDenominator);
        EvaluationGateResult gateResult = gateCalculator.pass(totals);
        return new EvaluationRun(
                Instant.now().toEpochMilli() + "-" + UUID.randomUUID() + "-evaluation",
                startedAt,
                Instant.now(),
                datasetPath.toString(),
                sha256(datasetPath),
                "Google Gemini Developer API",
                dataset.model(),
                "1.0.0",
                "Part-1B/src/main/resources/schemas/categorization-result.schema.json",
                repairOf,
                results,
                gateResult,
                gateResult.passed());
    }

    private ExpenseCategorizationRequest toRequest(EvaluationInput input) {
        BigDecimal amount = input.amount() == null
                ? null
                : new BigDecimal(input.amount().toString());
        String description = input.description() == null
                ? null
                : input.description().toString();
        return new ExpenseCategorizationRequest(description, amount);
    }

    private EvaluationCaseResult failedCaseResult(
            EvaluationCase evaluationCase,
            Boolean schemaPass,
            Boolean invariantPass,
            String failedCriterion,
            String observed,
            int attemptCount,
            String failureCategory,
            Integer httpStatus) {
        return new EvaluationCaseResult(
                evaluationCase.caseId(),
                evaluationCase.caseType(),
                schemaPass,
                invariantPass,
                false,
                null,
                false,
                null,
                null,
                null,
                Math.max(0, attemptCount - 1),
                List.of(failedCriterion),
                observed,
                attemptCount,
                failureCategory,
                httpStatus);
    }

    private EvaluationCaseResult failedTelemetryResult(
            EvaluationCase evaluationCase,
            CategorizationOutcome outcome) {
        String failedCriterion = switch (outcome.failureCategory()) {
            case "schema-invalid" -> "schema";
            case "invariant-invalid" -> "independent_invariant";
            default -> "provider";
        };
        String observed = switch (outcome.failureCategory()) {
            case "schema-invalid" -> "Schema validation failed";
            case "invariant-invalid" -> "Schema valid, independent invariant failed";
            case "configuration" -> "Provider configuration failed";
            case "timeout" -> "Provider call timed out";
            case "unavailable" -> "Provider unavailable";
            default -> "Provider call failed";
        };
        return new EvaluationCaseResult(
                evaluationCase.caseId(),
                evaluationCase.caseType(),
                outcome.failureCategory().equals("schema-invalid") ? false : null,
                outcome.failureCategory().equals("invariant-invalid") ? false : null,
                false,
                null,
                false,
                null,
                null,
                null,
                outcome.retryCount(),
                List.of(failedCriterion),
                observed,
                outcome.attemptCount(),
                outcome.failureCategory(),
                outcome.httpStatus());
    }

    private String sanitizedResponse(CategorizationResponse response) {
        return "category=" + response.category()
                + ";confidence=" + response.confidence()
                + ";explanation=provided";
    }

    public static String sha256(Path path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(Files.readString(path).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash evaluation evidence", exception);
        }
    }
}
