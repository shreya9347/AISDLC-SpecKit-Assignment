package com.example.expensesplitter.service;

import com.example.expensesplitter.dto.EqualSplitRequest;
import com.example.expensesplitter.dto.PercentageSplitRequest;
import com.example.expensesplitter.dto.SplitResponse;
import com.example.expensesplitter.exception.ExpenseSplitValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpenseSplitServiceTest {

    private ExpenseSplitService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseSplitService();
    }

    @Test
    void splitsNineHundredEquallyAmongThreeParticipants() {
        SplitResponse response = service.splitEqual(equalRequest("900.00", "A", "B", "C"));

        assertThat(shareAmounts(response)).containsExactly("300.00", "300.00", "300.00");
        assertExactTotal(response, "900.00");
    }

    @Test
    void distributesEqualSplitRemainderInRequestOrder() {
        EqualSplitRequest request = equalRequest("100.00", "A", "B", "C");

        SplitResponse response = service.splitEqual(request);
        SplitResponse repeated = service.splitEqual(request);

        assertThat(shareAmounts(response)).containsExactly("33.34", "33.33", "33.33");
        assertThat(shareAmounts(repeated)).containsExactlyElementsOf(shareAmounts(response));
        assertExactTotal(response, "100.00");
    }

    @Test
    void givesOneParticipantTheFullAmount() {
        SplitResponse response = service.splitEqual(equalRequest("12.34", "A"));

        assertThat(shareAmounts(response)).containsExactly("12.34");
        assertExactTotal(response, "12.34");
    }

    @Test
    void splitsOnePaiseAmongSeveralParticipantsWithoutNegativeShares() {
        SplitResponse response = service.splitEqual(equalRequest("0.01", "A", "B", "C"));

        assertThat(shareAmounts(response)).containsExactly("0.01", "0.00", "0.00");
        assertThat(response.shares()).allSatisfy(share -> {
            assertThat(share.amount().scale()).isEqualTo(2);
            assertThat(share.amount()).isNotNegative();
        });
        assertExactTotal(response, "0.01");
    }

    @Test
    void splitsOneThousandBySixtyAndFortyPercent() {
        SplitResponse response = service.splitByPercentage(percentageRequest(
                "1000.00", participant("A", "60"), participant("B", "40")));

        assertThat(shareAmounts(response)).containsExactly("600.00", "400.00");
        assertExactTotal(response, "1000.00");
    }

    @Test
    void assignsPercentageRemainderByLargestRemainderThenRequestOrder() {
        SplitResponse response = service.splitByPercentage(percentageRequest(
                "0.02",
                participant("A", "33.33"),
                participant("B", "33.33"),
                participant("C", "33.34")));

        assertThat(shareAmounts(response)).containsExactly("0.01", "0.00", "0.01");
        assertExactTotal(response, "0.02");
    }

    @Test
    void resolvesTiedPercentageRemaindersByRequestOrder() {
        SplitResponse response = service.splitByPercentage(percentageRequest(
                "0.01", participant("B", "50"), participant("A", "50")));

        assertThat(shareAmounts(response)).containsExactly("0.01", "0.00");
        assertThat(response.shares()).extracting("participantId").containsExactly("B", "A");
        assertExactTotal(response, "0.01");
    }

    @Test
    void supportsAZeroPercentParticipant() {
        SplitResponse response = service.splitByPercentage(percentageRequest(
                "10.00", participant("A", "0"), participant("B", "100")));

        assertThat(shareAmounts(response)).containsExactly("0.00", "10.00");
        assertExactTotal(response, "10.00");
    }

    @Test
    void rejectsAmountsWithMoreThanTwoFractionalDigits() {
        ExpenseSplitValidationException exception = assertThrows(
                ExpenseSplitValidationException.class,
                () -> service.splitEqual(equalRequest("1.230", "A")));

        assertThat(exception.getCode()).isEqualTo("INVALID_AMOUNT");
    }

    @Test
    void acceptsAnAmountWithTwoFractionalDigits() {
        SplitResponse response = service.splitEqual(equalRequest("1.23", "A"));

        assertThat(shareAmounts(response)).containsExactly("1.23");
        assertExactTotal(response, "1.23");
    }

    @Test
    void rejectsExactDuplicateParticipantIdsButAcceptsCaseOnlyDifferences() {
        assertThrows(ExpenseSplitValidationException.class,
                () -> service.splitEqual(equalRequest("1.00", "Alice", "Alice")));

        SplitResponse response = service.splitEqual(equalRequest("1.00", "Alice", "alice"));
        assertThat(response.shares()).extracting("participantId")
                .containsExactly("Alice", "alice");
    }

    @Test
    void rejectsPercentageTotalsThatAreNotExactlyOneHundred() {
        ExpenseSplitValidationException exception = assertThrows(
                ExpenseSplitValidationException.class,
                () -> service.splitByPercentage(percentageRequest(
                        "100.00", participant("A", "50"), participant("B", "40"))));

        assertThat(exception.getCode()).isEqualTo("INVALID_PERCENTAGES");
    }

    @Test
    void rejectsPercentageTotalsJustBelowOrAboveOneHundred() {
        assertThrows(ExpenseSplitValidationException.class,
                () -> service.splitByPercentage(percentageRequest(
                        "100.00", participant("A", "50"), participant("B", "49.99"))));
        assertThrows(ExpenseSplitValidationException.class,
                () -> service.splitByPercentage(percentageRequest(
                        "100.00", participant("A", "50"), participant("B", "50.01"))));
    }

    @Test
    void rejectsMissingParticipantPercentage() {
        PercentageSplitRequest request = percentageRequest(
                "100.00",
                new PercentageSplitRequest.Participant("A", null),
                participant("B", "100"));

        ExpenseSplitValidationException exception = assertThrows(
                ExpenseSplitValidationException.class,
                () -> service.splitByPercentage(request));

        assertThat(exception.getCode()).isEqualTo("INVALID_PERCENTAGE");
    }

    @Test
    void rejectsOutOfRangePercentages() {
        ExpenseSplitValidationException exception = assertThrows(
                ExpenseSplitValidationException.class,
                () -> service.splitByPercentage(percentageRequest(
                        "100.00", participant("A", "-1"), participant("B", "101"))));

        assertThat(exception.getCode()).isEqualTo("INVALID_PERCENTAGE");
    }

    private static EqualSplitRequest equalRequest(String amount, String... ids) {
        List<EqualSplitRequest.Participant> participants = List.of(ids).stream()
                .map(EqualSplitRequest.Participant::new)
                .toList();
        return new EqualSplitRequest(new BigDecimal(amount), participants);
    }

    private static PercentageSplitRequest percentageRequest(
            String amount, PercentageSplitRequest.Participant... participants) {
        return new PercentageSplitRequest(new BigDecimal(amount), List.of(participants));
    }

    private static PercentageSplitRequest.Participant participant(String id, String percentage) {
        return new PercentageSplitRequest.Participant(id, new BigDecimal(percentage));
    }

    private static List<String> shareAmounts(SplitResponse response) {
        return response.shares().stream()
                .map(share -> share.amount().toPlainString())
                .toList();
    }

    private static void assertExactTotal(SplitResponse response, String expected) {
        assertThat(response.amount().scale()).isEqualTo(2);
        assertThat(response.totalAllocated().scale()).isEqualTo(2);
        assertThat(response.totalAllocated()).isEqualByComparingTo(expected);
        assertThat(response.shares()).allSatisfy(share -> {
            assertThat(share.amount().scale()).isEqualTo(2);
            assertThat(share.amount()).isNotNegative();
        });
        assertThat(response.shares().stream()
                .map(share -> share.amount())
                .reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(expected);
    }
}
