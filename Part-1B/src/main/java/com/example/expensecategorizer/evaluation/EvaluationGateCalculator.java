package com.example.expensecategorizer.evaluation;

import org.springframework.stereotype.Component;

@Component
public class EvaluationGateCalculator {

    public double aggregate(double schemaRate, double invariantRate, double semanticRate) {
        double aggregate = 50.0 * schemaRate + 25.0 * invariantRate + 25.0 * semanticRate;
        return Math.round(aggregate * 100.0) / 100.0;
    }

    public EvaluationGateResult pass(EvaluationTotals totals) {
        double schemaRate = rate(totals.schemaPass(), totals.schemaDenominator());
        double invariantRate = rate(totals.invariantPass(), totals.invariantDenominator());
        double semanticRate = rate(totals.semanticPass(), totals.categorizationDenominator());
        double rejectionRate = rate(totals.rejectionPass(), totals.rejectionDenominator());
        double adversarialRate = rate(totals.adversarialPass(), totals.adversarialDenominator());
        double aggregate = aggregate(
                schemaRate / 100.0,
                invariantRate / 100.0,
                semanticRate / 100.0);

        boolean passed = schemaRate >= 100.0
                && invariantRate >= 100.0
                && rejectionRate >= 100.0
                && adversarialRate >= 100.0
                && aggregate >= 95.0;

        return new EvaluationGateResult(
                passed,
                schemaRate,
                invariantRate,
                semanticRate,
                rejectionRate,
                adversarialRate,
                aggregate,
                totals.schemaDenominator(),
                totals.invariantDenominator(),
                totals.categorizationDenominator(),
                totals.rejectionDenominator(),
                totals.adversarialDenominator());
    }

    private double rate(int pass, int denominator) {
        if (denominator == 0) {
            return 100.0;
        }
        return pass * 100.0 / denominator;
    }
}
