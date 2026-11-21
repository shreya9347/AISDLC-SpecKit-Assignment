package com.example.expensecategorizer.api.dto;

import java.math.BigDecimal;

public record CategorizationResponse(String category, BigDecimal confidence, String explanation) {
}
