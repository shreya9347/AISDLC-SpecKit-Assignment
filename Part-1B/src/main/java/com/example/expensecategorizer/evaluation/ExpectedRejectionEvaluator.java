package com.example.expensecategorizer.evaluation;

import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class ExpectedRejectionEvaluator {

    public boolean evaluate(EvaluationCase evaluationCase) {
        if (!"EXPECTED_REJECTION".equals(evaluationCase.caseType())) {
            return false;
        }
        Object description = evaluationCase.input().description();
        Object amount = evaluationCase.input().amount();
        if (description == null
                || !(description instanceof String text)
                || text.isBlank()) {
            return true;
        }
        if (amount == null) {
            return true;
        }
        try {
            BigDecimal numericAmount = new BigDecimal(amount.toString());
            return numericAmount.compareTo(BigDecimal.ZERO) <= 0;
        } catch (NumberFormatException exception) {
            return true;
        }
    }
}
