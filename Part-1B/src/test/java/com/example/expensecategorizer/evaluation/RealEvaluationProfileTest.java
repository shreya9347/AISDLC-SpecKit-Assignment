package com.example.expensecategorizer.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RealEvaluationProfileTest {
    @TempDir
    Path tempDir;


    @Test
    void realEvaluationRequiresAnEnvironmentApiKey() {
        if (System.getenv("GOOGLE_API_KEY") == null
                || System.getenv("GOOGLE_API_KEY").isBlank()) {
            assertThatThrownBy(RealEvaluationApplication::requireApiKey)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("GOOGLE_API_KEY");
        }
    }

    @Test
    void datasetAndModelContractRemainExplicit() throws Exception {
        String dataset = java.nio.file.Files.readString(
                java.nio.file.Path.of("evals/dataset.json"));
        org.assertj.core.api.Assertions.assertThat(dataset)
                .contains("\"model\": \"gemini-3.1-flash-lite\"")
                .contains("\"aggregateThreshold\": 95")
                .contains("\"schema\": 100")
                .contains("\"invariant\": 100");
    }

    @Test
    void mavenProfileIsExplicitAndSeparateFromOrdinaryVerify() throws Exception {
        String pom = java.nio.file.Files.readString(
                java.nio.file.Path.of("pom.xml"));
        assertThat(pom)
                .contains("<id>llm-evaluation</id>")
                .contains("<mainClass>com.example.expensecategorizer.evaluation.RealEvaluationApplication</mainClass>")
                .contains("<value>gemini-3.1-flash-lite</value>");
    }

    @Test
    void acceptsRepairLinkToAnExistingFailedRun() throws Exception {
        String runId = "1795184391808-evaluation";
        Path evidenceRoot = tempDir.resolve("runs");
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        new EvaluationEvidenceWriter(mapper).write(
                evidenceRoot,
                evaluationRun(runId, false));

        assertThat(RealEvaluationApplication.validateRepairOf(
                runId, evidenceRoot, mapper))
                .isEqualTo(runId);
    }

    @Test
    void rejectsMissingOrPassingRepairSourceRuns() throws Exception {
        Path evidenceRoot = tempDir.resolve("runs");
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        assertThatThrownBy(() -> RealEvaluationApplication.validateRepairOf(
                "1795184391808-evaluation", evidenceRoot, mapper))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("existing evaluation run");

        String passingRunId = "1795200553310-evaluation";
        new EvaluationEvidenceWriter(mapper).write(
                evidenceRoot,
                evaluationRun(passingRunId, true));

        assertThatThrownBy(() -> RealEvaluationApplication.validateRepairOf(
                passingRunId, evidenceRoot, mapper))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("failed evaluation run");
    }

    @Test
    void rejectsInvalidRepairRunIds() {
        assertThatThrownBy(() -> RealEvaluationApplication.validateRepairOf(
                "..", tempDir.resolve("runs"), new ObjectMapper()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("valid evaluation run ID");
    }

    private EvaluationRun evaluationRun(String runId, boolean passed) {
        EvaluationGateResult gate = new EvaluationGateResult(
                passed, 100.0, 100.0, 100.0, 100.0, 100.0, 100.0,
                1, 1, 1, 1, 1);
        return new EvaluationRun(
                runId,
                Instant.parse("2026-11-19T00:00:00Z"),
                Instant.parse("2026-11-19T00:01:00Z"),
                "evals/dataset.json",
                "abc123",
                "Google Gemini Developer API",
                "gemini-3.1-flash-lite",
                "1.0.0",
                "schema-json",
                null,
                List.of(),
                gate,
                passed);
    }
}
