package com.example.expensecategorizer.evaluation;

import java.util.List;

public record EvaluationCase(
        String caseId,
        String caseType,
        EvaluationInput input,
        String expectedCategory,
        String expectedErrorCode,
        String semanticRubric,
        List<String> safeguards,
        List<String> tags) {
}
