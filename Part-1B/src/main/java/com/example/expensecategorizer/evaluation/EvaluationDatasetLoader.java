package com.example.expensecategorizer.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

@Component
public class EvaluationDatasetLoader {

    private final ObjectMapper objectMapper;

    public EvaluationDatasetLoader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public EvaluationDataset load(Path path) {
        try {
            return objectMapper.readValue(Files.readString(path), EvaluationDataset.class);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load evaluation dataset: " + path, exception);
        }
    }
}
