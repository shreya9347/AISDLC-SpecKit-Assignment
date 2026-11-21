package com.example.expensecategorizer.integration;

import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import java.util.ArrayDeque;
import java.util.Queue;

public class CategorizationModelClientStub implements CategorizationModelClient {

    private final Queue<String> responses = new ArrayDeque<>();

    public void enqueue(String response) {
        responses.add(response);
    }

    @Override
    public String categorize(ExpenseCategorizationRequest request) {
        String response = responses.poll();
        if (response == null) {
            throw new IllegalStateException("No stub response configured");
        }
        return response;
    }
}
