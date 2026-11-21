package com.example.expensesplitter.service;

import com.example.expensesplitter.dto.EqualSplitRequest;
import com.example.expensesplitter.dto.PercentageSplitRequest;
import com.example.expensesplitter.dto.SplitResponse;
import com.example.expensesplitter.dto.SplitShareResponse;
import com.example.expensesplitter.exception.ExpenseSplitValidationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ExpenseSplitService {

    private static final BigDecimal ONE_PAISE = new BigDecimal("0.01");

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public SplitResponse splitEqual(EqualSplitRequest request) {
        BigDecimal amount = validatedAmount(request == null ? null : request.amount());
        List<EqualSplitRequest.Participant> participants =
                validatedEqualParticipants(request == null ? null : request.participants());
        validateUniqueIds(participants.stream()
                .map(EqualSplitRequest.Participant::participantId)
                .toList());

        BigDecimal baseShare = amount.divide(
                BigDecimal.valueOf(participants.size()), 2, RoundingMode.DOWN);
        BigDecimal remaining = amount.subtract(
                baseShare.multiply(BigDecimal.valueOf(participants.size())));
        int extraPaise = remaining.movePointRight(2).intValueExact();

        List<SplitShareResponse> shares = new ArrayList<>(participants.size());
        for (int index = 0; index < participants.size(); index++) {
            BigDecimal share = baseShare;
            if (index < extraPaise) {
                share = share.add(ONE_PAISE);
            }
            shares.add(new SplitShareResponse(participants.get(index).participantId(), share));
        }
        return response(amount, "equal", shares);
    }

    public SplitResponse splitByPercentage(PercentageSplitRequest request) {
        BigDecimal amount = validatedAmount(request == null ? null : request.amount());
        List<PercentageSplitRequest.Participant> participants =
                validatedPercentageParticipants(request == null ? null : request.participants());
        validateUniqueIds(participants.stream()
                .map(PercentageSplitRequest.Participant::participantId)
                .toList());

        BigDecimal percentageTotal = participants.stream()
                .map(PercentageSplitRequest.Participant::percentage)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (percentageTotal.compareTo(ONE_HUNDRED) != 0) {
            throw new ExpenseSplitValidationException(
                    "INVALID_PERCENTAGES",
                    "Participant percentages must total exactly 100.",
                    "participants");
        }

        List<BigDecimal> roundedShares = new ArrayList<>(participants.size());
        List<Remainder> remainders = new ArrayList<>(participants.size());
        BigDecimal roundedTotal = BigDecimal.ZERO.setScale(2);
        for (int index = 0; index < participants.size(); index++) {
            BigDecimal exactShare = amount.multiply(participants.get(index).percentage())
                    .divide(ONE_HUNDRED);
            BigDecimal roundedShare = exactShare.setScale(2, RoundingMode.DOWN);
            roundedShares.add(roundedShare);
            roundedTotal = roundedTotal.add(roundedShare);
            remainders.add(new Remainder(index, exactShare.subtract(roundedShare)));
        }

        int remainingPaise = amount.subtract(roundedTotal).movePointRight(2).intValueExact();
        remainders.sort(Comparator.comparing(Remainder::fractionalRemainder)
                .reversed()
                .thenComparingInt(Remainder::participantIndex));
        for (int index = 0; index < remainingPaise; index++) {
            int participantIndex = remainders.get(index).participantIndex();
            roundedShares.set(participantIndex, roundedShares.get(participantIndex).add(ONE_PAISE));
        }

        List<SplitShareResponse> shares = new ArrayList<>(participants.size());
        for (int index = 0; index < participants.size(); index++) {
            shares.add(new SplitShareResponse(
                    participants.get(index).participantId(), roundedShares.get(index)));
        }
        return response(amount, "percentage", shares);
    }

    private BigDecimal validatedAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ExpenseSplitValidationException(
                    "INVALID_AMOUNT", "Amount must be greater than zero.", "amount");
        }
        if (amount.scale() > 2) {
            throw new ExpenseSplitValidationException(
                    "INVALID_AMOUNT", "Amount must have at most two fractional digits.", "amount");
        }
        return amount.setScale(2);
    }

    private List<EqualSplitRequest.Participant> validatedEqualParticipants(
            List<EqualSplitRequest.Participant> participants) {
        if (participants == null || participants.isEmpty()) {
            throw new ExpenseSplitValidationException(
                    "INVALID_PARTICIPANTS", "At least one participant is required.", "participants");
        }
        if (participants.stream().anyMatch(p -> p == null || isBlank(p.participantId()))) {
            throw new ExpenseSplitValidationException(
                    "INVALID_PARTICIPANTS", "Participant IDs must be nonblank.", "participants");
        }
        return participants;
    }

    private List<PercentageSplitRequest.Participant> validatedPercentageParticipants(
            List<PercentageSplitRequest.Participant> participants) {
        if (participants == null || participants.isEmpty()) {
            throw new ExpenseSplitValidationException(
                    "INVALID_PARTICIPANTS", "At least one participant is required.", "participants");
        }
        for (PercentageSplitRequest.Participant participant : participants) {
            if (participant == null || isBlank(participant.participantId())) {
                throw new ExpenseSplitValidationException(
                        "INVALID_PARTICIPANTS", "Participant IDs must be nonblank.", "participants");
            }
            BigDecimal percentage = participant.percentage();
            if (percentage == null || percentage.signum() < 0
                    || percentage.compareTo(ONE_HUNDRED) > 0) {
                throw new ExpenseSplitValidationException(
                        "INVALID_PERCENTAGE",
                        "Each percentage must be between 0 and 100 inclusive.",
                        "participants");
            }
        }
        return participants;
    }

    private void validateUniqueIds(List<String> participantIds) {
        Set<String> seen = new HashSet<>();
        for (String participantId : participantIds) {
            if (!seen.add(participantId)) {
                throw new ExpenseSplitValidationException(
                        "DUPLICATE_PARTICIPANT_ID",
                        "Participant IDs must be unique using exact, case-sensitive comparison.",
                        "participants");
            }
        }
    }

    private SplitResponse response(
            BigDecimal amount, String method, List<SplitShareResponse> shares) {
        BigDecimal totalAllocated = shares.stream()
                .map(SplitShareResponse::amount)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new SplitResponse(amount, method, List.copyOf(shares), totalAllocated);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record Remainder(int participantIndex, BigDecimal fractionalRemainder) {
    }
}
