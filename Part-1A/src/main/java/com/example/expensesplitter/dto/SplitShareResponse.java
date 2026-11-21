package com.example.expensesplitter.dto;

import java.math.BigDecimal;

public record SplitShareResponse(String participantId, BigDecimal amount) {
}
