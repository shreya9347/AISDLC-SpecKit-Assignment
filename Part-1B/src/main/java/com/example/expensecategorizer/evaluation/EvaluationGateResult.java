package com.example.expensecategorizer.evaluation;

public record EvaluationGateResult(
        boolean passed,
        double schemaRate,
        double invariantRate,
        double semanticRate,
        double rejectionRate,
        double adversarialRate,
        double aggregate,
        int schemaDenominator,
        int invariantDenominator,
        int semanticDenominator,
        int rejectionDenominator,
        int adversarialDenominator) {
}
