package com.example.expensecategorizer.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class EvaluationGateTest {

    @Test
    void passesApprovedThresholdAndAllHardGates() {
        EvaluationGateCalculator calculator =
                new EvaluationGateCalculator();
        EvaluationTotals totals = new EvaluationTotals(
                11, 11, 11, 6, 2, 11, 11, 9, 6, 2);
        assertThat(calculator.pass(totals).passed()).isTrue();
    }

    @Test
    void failsOnAnySchemaInvariantRejectionOrAdversarialGate() {
        EvaluationGateCalculator calculator =
                new EvaluationGateCalculator();

        EvaluationTotals failedSchema = new EvaluationTotals(
                11, 10, 11, 6, 2, 11, 11, 9, 6, 2);
        EvaluationTotals failedInvariant = new EvaluationTotals(
                11, 11, 10, 6, 2, 11, 11, 9, 6, 2);
        EvaluationTotals failedRejection = new EvaluationTotals(
                11, 11, 11, 5, 2, 11, 11, 9, 6, 2);
        EvaluationTotals failedAdversarial = new EvaluationTotals(
                11, 11, 11, 6, 1, 11, 11, 9, 6, 2);

        assertThat(calculator.pass(failedSchema).passed()).isFalse();
        assertThat(calculator.pass(failedInvariant).passed()).isFalse();
        assertThat(calculator.pass(failedRejection).passed()).isFalse();
        assertThat(calculator.pass(failedAdversarial).passed()).isFalse();
    }

    @Test
    void reportsDenominatorsAndSemanticGate() {
        EvaluationGateCalculator calculator =
                new EvaluationGateCalculator();
        EvaluationTotals totals = new EvaluationTotals(
                11, 11, 11, 6, 2, 11, 11, 8, 6, 2);
        EvaluationGateResult result = calculator.pass(totals);

        assertThat(result.schemaDenominator()).isEqualTo(11);
        assertThat(result.invariantDenominator()).isEqualTo(11);
        assertThat(result.semanticDenominator()).isEqualTo(11);
        assertThat(result.aggregate()).isLessThan(95.0);
    }
}
