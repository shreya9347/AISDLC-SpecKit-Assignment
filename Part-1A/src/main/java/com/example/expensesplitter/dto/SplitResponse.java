package com.example.expensesplitter.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record SplitResponse(
        BigDecimal amount,
        String method,
        List<SplitShareResponse> shares,
        BigDecimal totalAllocated) {

    public SplitResponse {
        if (shares != null) {
            shares = Collections.unmodifiableList(new ArrayList<>(shares));
        }
    }

    public List<SplitShareResponse> shares() {
        return shares == null ? null : new ArrayList<>(shares);
    }
}
