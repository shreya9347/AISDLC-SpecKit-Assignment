package com.example.expensecategorizer.evaluation;

import java.util.List;

public record EvaluationCaseResult(
        String caseId,
        String caseType,
        Boolean schemaPass,
        Boolean invariantPass,
        Boolean semanticPass,
        Boolean rejectionPass,
        Boolean adversarialPass,
        String observedCategory,
        String observedExplanation,
        String observedErrorCode,
        int retryCount,
        List<String> failedCriteria,
        String observedSanitizedOutput,
        int attemptCount,
        String failureCategory,
        Integer httpStatus) {
}
