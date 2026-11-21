package com.example.expensecategorizer.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AggregateScoreTest {

    @Test
    void computesApprovedWeightedFormula() {
        EvaluationGateCalculator calculator =
                new EvaluationGateCalculator();
        double score = calculator.aggregate(1.0, 1.0, 0.8);
        assertThat(score).isEqualTo(95.0);
    }

    @Test
    void returnsZeroIfAllCategorizationRatesFail() {
        EvaluationGateCalculator calculator =
                new EvaluationGateCalculator();
        assertThat(calculator.aggregate(0.0, 0.0, 0.0)).isEqualTo(0.0);
    }
}
