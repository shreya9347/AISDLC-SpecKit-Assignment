package com.example.expensesplitter.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DtoListImmutabilityTest {

    @Test
    void equalSplitRequestCopiesItsParticipantListOnInputAndOutput() {
        List<EqualSplitRequest.Participant> source = new ArrayList<>(List.of(
                new EqualSplitRequest.Participant("A"),
                new EqualSplitRequest.Participant("B")));
        EqualSplitRequest request = new EqualSplitRequest(new BigDecimal("10.00"), source);

        source.clear();
        request.participants().add(new EqualSplitRequest.Participant("C"));

        assertThat(request.participants()).extracting(EqualSplitRequest.Participant::participantId)
                .containsExactly("A", "B");
    }

    @Test
    void percentageSplitRequestCopiesItsParticipantListOnInputAndOutput() {
        List<PercentageSplitRequest.Participant> source = new ArrayList<>(List.of(
                new PercentageSplitRequest.Participant("A", new BigDecimal("40")),
                new PercentageSplitRequest.Participant("B", new BigDecimal("60"))));
        PercentageSplitRequest request =
                new PercentageSplitRequest(new BigDecimal("10.00"), source);

        source.clear();
        request.participants().add(
                new PercentageSplitRequest.Participant("C", BigDecimal.ZERO));

        assertThat(request.participants()).extracting(PercentageSplitRequest.Participant::participantId)
                .containsExactly("A", "B");
    }

    @Test
    void splitResponseCopiesItsSharesListOnInputAndOutput() {
        List<SplitShareResponse> source = new ArrayList<>(List.of(
                new SplitShareResponse("A", new BigDecimal("4.00")),
                new SplitShareResponse("B", new BigDecimal("6.00"))));
        SplitResponse response =
                new SplitResponse(new BigDecimal("10.00"), "equal", source, new BigDecimal("10.00"));

        source.clear();
        response.shares().add(new SplitShareResponse("C", BigDecimal.ZERO));

        assertThat(response.shares()).extracting(SplitShareResponse::participantId)
                .containsExactly("A", "B");
    }
}
