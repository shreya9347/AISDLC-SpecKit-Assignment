package com.example.expensecategorizer.evaluation;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record EvaluationInput(Object description, Object amount) {
}
