package com.example.expensecategorizer.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OutputValidationTest {

    private final CategorizationInvariantValidator validator =
            new CategorizationInvariantValidator();

    @Test
    void acceptsAllSevenAllowedCategories() {
        for (String category : new String[]{
                "Food", "Travel", "Shopping", "Bills",
                "Healthcare", "Entertainment", "Others"}) {
            BigDecimal confidence = "Others".equals(category)
                    ? new BigDecimal("0.5")
                    : new BigDecimal("0.8");
            assertThatCode(() -> validator.validate(
                    new CategorizationResponse(category, confidence, "Valid explanation")))
                    .doesNotThrowAnyException();
        }
    }

    @Test
    void rejectsUnknownCategoryAndOutOfRangeConfidence() {
        assertThatThrownBy(() -> validator.validate(
                new CategorizationResponse(
                        "Utilities", new BigDecimal("0.8"), "Valid explanation")))
                .isInstanceOf(InvalidModelOutputException.class);
        assertThatThrownBy(() -> validator.validate(
                new CategorizationResponse(
                        "Bills", new BigDecimal("1.01"), "Valid explanation")))
                .isInstanceOf(InvalidModelOutputException.class);
    }

    @Test
    void rejectsBlankExplanation() {
        assertThatThrownBy(() -> validator.validate(
                new CategorizationResponse(
                        "Bills", new BigDecimal("0.8"), "   ")))
                .isInstanceOf(InvalidModelOutputException.class);
    }
}
