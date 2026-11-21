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

class EvaluationEvidenceTest {

    @TempDir
    Path tempDir;

    @Test
    void writesImmutableRunWithDenyingSecretsAndRepairLink() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EvaluationEvidenceWriter writer = new EvaluationEvidenceWriter(mapper);
        EvaluationGateResult gate = new EvaluationGateResult(
                false, 90.0, 100.0, 80.0, 100.0, 100.0, 92.5,
                11, 11, 11, 6, 2);
        EvaluationRun run = new EvaluationRun(
                "test-run",
                Instant.parse("2026-11-19T00:00:00Z"),
                Instant.parse("2026-11-19T00:01:00Z"),
                "Part-1B/evals/dataset.json",
                "abc123",
                "Google Gemini Developer API",
                "gemini-3.1-flash-lite",
                "1.0.0",
                "schema-json",
                "prior-run",
                List.of(),
                gate,
                false);

        Path file = writer.write(tempDir.resolve("runs"), run);
        String json = Files.readString(file);

        assertThat(file).exists();
        assertThat(json).contains("\"runId\" : \"test-run\"");
        assertThat(json).contains("\"repairOf\" : \"prior-run\"");
        assertThat(json).doesNotContain("GOOGLE_API_KEY");
        assertThat(json).doesNotContain("Authorization");
    }

    @Test
    void refusesToOverwriteAnExistingRunReport() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EvaluationEvidenceWriter writer = new EvaluationEvidenceWriter(mapper);
        Path evidenceRoot = tempDir.resolve("runs");
        Path existingReport = evidenceRoot.resolve("same-run").resolve("evaluation-run.json");
        Files.createDirectories(existingReport.getParent());
        Files.writeString(existingReport, "preserved genuine evidence");

        EvaluationGateResult gate = new EvaluationGateResult(
                false, 90.0, 100.0, 80.0, 100.0, 100.0, 92.5,
                11, 11, 11, 6, 2);
        EvaluationRun run = new EvaluationRun(
                "same-run",
                Instant.parse("2026-11-19T00:00:00Z"),
                Instant.parse("2026-11-19T00:01:00Z"),
                "Part-1B/evals/dataset.json",
                "abc123",
                "Google Gemini Developer API",
                "gemini-3.1-flash-lite",
                "1.0.0",
                "schema-json",
                null,
                List.of(),
                gate,
                false);

        assertThatThrownBy(() -> writer.write(evidenceRoot, run))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Unable to write evaluation evidence");
        assertThat(Files.readString(existingReport))
                .isEqualTo("preserved genuine evidence");
    }
}
