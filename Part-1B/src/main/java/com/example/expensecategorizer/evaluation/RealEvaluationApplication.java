package com.example.expensecategorizer.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication(scanBasePackages = "com.example.expensecategorizer")
public class RealEvaluationApplication {
    private static final Pattern RUN_ID_PATTERN = Pattern.compile(
            "\\d+(?:-[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-"
                    + "[0-9a-fA-F]{4}-[0-9a-fA-F]{12})?-evaluation");

    public static void main(String[] args) {
        SpringApplication.run(RealEvaluationApplication.class, args);
    }

    @Bean
    public CommandLineRunner realEvaluationRunner(
            EvaluationRunner evaluationRunner,
            EvaluationEvidenceWriter evidenceWriter,
            ObjectMapper objectMapper,
            @Value("${CATEGORIZER_REPAIR_OF:}") String repairOf) {
        return args -> {
            requireApiKey();

            Path dataset = args.length == 0
                    ? Path.of("evals/dataset.json")
                    : Path.of(args[0]);
            if (!Files.isRegularFile(dataset)) {
                throw new IllegalStateException("Evaluation dataset not found: " + dataset);
            }

            String validatedRepairOf = validateRepairOf(
                    repairOf,
                    Path.of("evidence/runs"),
                    objectMapper);
            EvaluationRun run = evaluationRunner.run(dataset, validatedRepairOf);
            Path evidenceFile = evidenceWriter.write(
                    Path.of("evidence/runs"),
                    run);

            System.out.println("Evaluation evidence written to " + evidenceFile.toAbsolutePath());
            if (!run.passed()) {
                throw new IllegalStateException(
                        "Gemini evaluation failed approved gates; no PASS decision was fabricated");
            }
        };
    }

    static String validateRepairOf(
            String repairOf,
            Path evidenceRoot,
            ObjectMapper objectMapper) throws java.io.IOException {
        if (repairOf == null || repairOf.isBlank()) {
            return null;
        }
        if (!RUN_ID_PATTERN.matcher(repairOf).matches()) {
            throw new IllegalArgumentException("repairOf must be a valid evaluation run ID");
        }

        Path root = evidenceRoot.toAbsolutePath().normalize();
        Path sourceReport = root.resolve(repairOf)
                .resolve("evaluation-run.json")
                .normalize();
        if (!sourceReport.startsWith(root) || !Files.isRegularFile(sourceReport)) {
            throw new IllegalArgumentException(
                    "repairOf must reference an existing evaluation run");
        }

        EvaluationRun sourceRun = objectMapper.readValue(sourceReport.toFile(), EvaluationRun.class);
        if (!repairOf.equals(sourceRun.runId()) || sourceRun.passed()) {
            throw new IllegalArgumentException(
                    "repairOf must reference a preserved failed evaluation run");
        }
        return repairOf;
    }

    static void requireApiKey() {
        String apiKey = System.getenv("GOOGLE_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "GOOGLE_API_KEY is required only for the llm-evaluation Maven profile");
        }
    }
}
