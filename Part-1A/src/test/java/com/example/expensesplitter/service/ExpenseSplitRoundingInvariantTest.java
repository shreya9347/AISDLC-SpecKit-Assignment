package com.example.expensesplitter.service;

import com.example.expensesplitter.dto.EqualSplitRequest;
import com.example.expensesplitter.dto.PercentageSplitRequest;
import com.example.expensesplitter.dto.SplitResponse;
import com.example.expensesplitter.dto.SplitShareResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

class ExpenseSplitRoundingInvariantTest {

    private final ExpenseSplitService service = new ExpenseSplitService();

    @Test
    void allSplitCasesHaveNonnegativeTwoDecimalSharesSummingExactlyToAmount() {
        List<Supplier<SplitResponse>> cases = List.of(
                () -> service.splitEqual(equalRequest("100.00", "A", "B", "C")),
                () -> service.splitEqual(equalRequest("0.01", "A", "B", "C", "D")),
                () -> service.splitByPercentage(percentageRequest("0.02",
                        percentageParticipant("A", "33.33"),
                        percentageParticipant("B", "33.33"),
                        percentageParticipant("C", "33.34"))),
                () -> service.splitByPercentage(percentageRequest("0.01",
                        percentageParticipant("A", "50"),
                        percentageParticipant("B", "50"))),
                () -> service.splitByPercentage(percentageRequest("10.00",
                        percentageParticipant("A", "0"),
                        percentageParticipant("B", "100"))));

        for (Supplier<SplitResponse> splitCase : cases) {
            assertInvariant(splitCase.get());
        }
    }

    private static void assertInvariant(SplitResponse response) {
        assertThat(response.amount().scale()).isEqualTo(2);
        assertThat(response.totalAllocated().scale()).isEqualTo(2);
        assertThat(response.shares()).allSatisfy(share -> {
            assertThat(share.amount().scale()).isEqualTo(2);
            assertThat(share.amount()).isNotNegative();
        });
        BigDecimal sum = response.shares().stream()
                .map(SplitShareResponse::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sum).isEqualByComparingTo(response.amount());
        assertThat(response.totalAllocated()).isEqualByComparingTo(response.amount());
    }

    private static EqualSplitRequest equalRequest(String amount, String... ids) {
        return new EqualSplitRequest(new BigDecimal(amount), List.of(ids).stream()
                .map(EqualSplitRequest.Participant::new)
                .toList());
    }

    private static PercentageSplitRequest percentageRequest(
            String amount, PercentageSplitRequest.Participant... participants) {
        return new PercentageSplitRequest(new BigDecimal(amount), List.of(participants));
    }

    private static PercentageSplitRequest.Participant percentageParticipant(
            String id, String percentage) {
        return new PercentageSplitRequest.Participant(id, new BigDecimal(percentage));
    }
}
