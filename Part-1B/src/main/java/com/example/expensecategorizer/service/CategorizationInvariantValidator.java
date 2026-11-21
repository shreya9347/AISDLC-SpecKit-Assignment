package com.example.expensecategorizer.service;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.Category;
import java.math.BigDecimal;
import java.util.EnumSet;
import org.springframework.stereotype.Component;

@Component
public class CategorizationInvariantValidator {

    public void validate(CategorizationResponse response) {
        if (response == null) {
            throw new OutputInvariantException("Model response is missing");
        }
        if (response.category() == null
                || !EnumSet.allOf(Category.class).stream()
                        .map(Category::name)
                        .anyMatch(response.category()::equals)) {
            throw new OutputInvariantException("Category is not allowed");
        }
        BigDecimal confidence = response.confidence();
        if (confidence == null
                || confidence.compareTo(BigDecimal.ZERO) < 0
                || confidence.compareTo(BigDecimal.ONE) > 0) {
            throw new OutputInvariantException("Confidence is outside 0 through 1");
        }
        String explanation = response.explanation();
        if (explanation == null
                || explanation.isBlank()
                || explanation.length() > 200) {
            throw new OutputInvariantException("Explanation is invalid");
        }
        if ("Others".equals(response.category())
                && confidence.compareTo(new BigDecimal("0.5")) > 0) {
            throw new OutputInvariantException("Ambiguity confidence exceeds 0.5");
        }
    }
}
