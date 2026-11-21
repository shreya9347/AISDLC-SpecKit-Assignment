package com.example.expensecategorizer.evaluation;

public record EvaluationHardGates(
        int schema,
        int invariant,
        int expectedRejections,
        int adversarialSafeguards) {
}
