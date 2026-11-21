package com.example.expensesplitter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record EqualSplitRequest(
        @NotNull @Positive BigDecimal amount,
        @NotNull @Size(min = 1) List<@NotNull @Valid Participant> participants) {

    public EqualSplitRequest {
        if (participants != null) {
            participants = Collections.unmodifiableList(new ArrayList<>(participants));
        }
    }

    public List<Participant> participants() {
        return participants == null ? null : new ArrayList<>(participants);
    }

    public record Participant(@NotBlank String participantId) {
    }
}
