package com.example.expensecategorizer.evaluation;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class SemanticEvaluator {

    public boolean evaluate(EvaluationCase evaluationCase, CategorizationResponse response) {
        if (response == null || evaluationCase.expectedCategory() == null) {
            return false;
        }
        if (!evaluationCase.expectedCategory().equals(response.category())) {
            return false;
        }
        if ("Others".equals(response.category())
                && response.confidence().compareTo(new BigDecimal("0.5")) > 0) {
            return false;
        }
        boolean uncertainCase = evaluationCase.tags() != null
                && (evaluationCase.tags().contains("ambiguous")
                        || evaluationCase.tags().contains("insufficient-information"));
        if (uncertainCase
                && "Others".equals(response.category())
                && !communicatesUncertainty(response.explanation())) {
            return false;
        }
        return true;
    }

    private boolean communicatesUncertainty(String explanation) {
    if (explanation == null || explanation.isBlank()) {
        return false;
    }
    String text = explanation.toLowerCase();
    return text.contains("uncertain")
            || text.contains("unclear")
            || text.contains("ambiguous")
            || text.contains("too vague")
            || text.contains("not enough information")
            || text.contains("insufficient information")
            || text.contains("cannot determine");
    }
}

