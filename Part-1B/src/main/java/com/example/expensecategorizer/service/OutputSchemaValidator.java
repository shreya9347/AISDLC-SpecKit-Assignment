package com.example.expensecategorizer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class OutputSchemaValidator {

    private final ObjectMapper objectMapper;
    private final Schema schema;

    public OutputSchemaValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        SchemaRegistry registry = SchemaRegistry.withDefaultDialect(
                SpecificationVersion.DRAFT_2020_12);
        try (InputStream input = getClass().getResourceAsStream(
                "/schemas/categorization-result.schema.json")) {
            if (input == null) {
                throw new IllegalStateException("Categorization JSON Schema is missing");
            }
            schema = registry.getSchema(input);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load Categorization JSON Schema", exception);
        }
    }

    public Set<String> validate(String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            return schema.validate(root).stream()
                    .map(error -> error.getMessage())
                    .collect(java.util.stream.Collectors.toSet());
        } catch (IOException exception) {
            throw new InvalidModelOutputException("Model response is not valid JSON");
        }
    }
}
