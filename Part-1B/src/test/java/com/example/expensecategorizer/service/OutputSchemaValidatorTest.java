package com.example.expensecategorizer.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class OutputSchemaValidatorTest {

    private final OutputSchemaValidator validator =
            new OutputSchemaValidator(new ObjectMapper());

    @Test
    void acceptsExactValidContract() {
        assertThat(validator.validate(
                "{\"category\":\"Food\",\"confidence\":0.9,\"explanation\":\"Restaurant meal\"}"))
                .isEmpty();
    }

    @Test
    void rejectsExtraProperties() {
        assertThat(validator.validate(
                "{\"category\":\"Food\",\"confidence\":0.9,\"explanation\":\"Restaurant meal\",\"extra\":\"x\"}"))
                .isNotEmpty();
    }

    @Test
    void rejectsInvalidJson() {
        org.junit.jupiter.api.Assertions.assertThrows(
                InvalidModelOutputException.class,
                () -> validator.validate("{not-json"));
    }
}
