package com.example.expensecategorizer.evaluation;

public record EvaluationTotals(
        int categorizationDenominator,
        int schemaPass,
        int invariantPass,
        int rejectionPass,
        int adversarialPass,
        int schemaDenominator,
        int invariantDenominator,
        int semanticPass,
        int rejectionDenominator,
        int adversarialDenominator) {
}
