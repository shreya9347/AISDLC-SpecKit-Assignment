package com.example.expensecategorizer.integration;

import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;

public interface CategorizationModelClient {
    String categorize(ExpenseCategorizationRequest request);
}
