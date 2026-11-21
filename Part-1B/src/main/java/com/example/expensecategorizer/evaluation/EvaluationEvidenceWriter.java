package com.example.expensecategorizer.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.springframework.stereotype.Component;

@Component
public class EvaluationEvidenceWriter {

    private final ObjectMapper objectMapper;

    public EvaluationEvidenceWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.copy()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public Path write(Path evidenceRoot, EvaluationRun run) {
        if (run == null || run.runId() == null || run.runId().isBlank()) {
            throw new IllegalArgumentException("Evaluation run and run ID are required");
        }

        Path absoluteRoot = evidenceRoot.toAbsolutePath().normalize();
        Path absoluteRunDirectory = absoluteRoot.resolve(run.runId()).normalize();
        if (!absoluteRunDirectory.startsWith(absoluteRoot)
                || absoluteRunDirectory.equals(absoluteRoot)) {
            throw new IllegalArgumentException("Evaluation run ID is not a valid directory name");
        }

        Path runDirectory = evidenceRoot.resolve(run.runId());
        try {
            Files.createDirectories(evidenceRoot);
            Files.createDirectory(runDirectory);
            Path runFile = runDirectory.resolve("evaluation-run.json");
            byte[] report = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsBytes(run);
            Files.write(
                    runFile,
                    report,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE);
            return runFile;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write evaluation evidence", exception);
        }
    }
}
