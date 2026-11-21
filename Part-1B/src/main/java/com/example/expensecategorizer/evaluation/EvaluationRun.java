package com.example.expensecategorizer.evaluation;

import java.time.Instant;
import java.util.List;

public record EvaluationRun(
        String runId,
        Instant startedAt,
        Instant completedAt,
        String datasetPath,
        String datasetHash,
        String provider,
        String model,
        String promptVersion,
        String schemaHash,
        String repairOf,
        List<EvaluationCaseResult> caseResults,
        EvaluationGateResult gateResult,
        boolean passed) {
}
