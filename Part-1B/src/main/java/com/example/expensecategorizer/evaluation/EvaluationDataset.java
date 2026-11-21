package com.example.expensecategorizer.evaluation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EvaluationDataset(
        String datasetVersion,
        String model,
        String aggregateFormula,
        int aggregateThreshold,
        EvaluationHardGates hardGates,
        List<EvaluationCase> cases) {
}
