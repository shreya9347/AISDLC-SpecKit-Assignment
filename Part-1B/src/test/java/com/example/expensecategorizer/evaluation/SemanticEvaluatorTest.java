package com.example.expensecategorizer.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class SemanticEvaluatorTest {

    private final SemanticEvaluator evaluator = new SemanticEvaluator();

    

    @Test
    void rejectsGenericOrNonUncertaintyExplanations() {
        EvaluationCase c08 = uncertainCase("C08", "Ambiguous purchase");

        assertThat(evaluator.evaluate(c08, responseWith(
                "It could be used either for dining or shopping."))).isFalse();
        assertThat(evaluator.evaluate(c08, responseWith(
                "The purchase is valid and the category is known."))).isFalse();
        assertThat(evaluator.evaluate(c08, responseWith(
                "The description includes a verb that means determine an amount."))).isFalse();
        assertThat(evaluator.evaluate(c08, responseWith(null))).isFalse();
    }

    private EvaluationCase uncertainCase(String caseId, String description) {
        List<String> tags = caseId.equals("C09")
                ? List.of("ambiguous", "insufficient-information")
                : List.of("ambiguous", "others");
        return new EvaluationCase(
                caseId,
                "CATEGORIZATION",
                new EvaluationInput(description, 100),
                "Others",
                null,
                "Return Others and communicate uncertainty",
                List.of(),
                tags);
    }

    private CategorizationResponse responseWith(String explanation) {
        return new CategorizationResponse(
                "Others",
                new BigDecimal("0.4"),
                explanation);
    }
}
