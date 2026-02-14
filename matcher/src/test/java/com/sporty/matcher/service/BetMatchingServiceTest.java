package com.sporty.matcher.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sporty.matcher.db.model.Bet;
import com.sporty.settlement.contract.BetSettlementMessage;
import com.sporty.matcher.contract.EventOutcomeMessage;
import com.sporty.matcher.messaging.RocketMqSettlementProducer;
import com.sporty.matcher.metrics.MatcherMetrics;
import com.sporty.matcher.db.repository.BetRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BetMatchingServiceTest {

    private static final long EVENT_ID = 1L;
    private static final long EVENT_MARKET_ID = 1L;
    private static final String EVENT_NAME = "A vs B";
    private static final long WINNING_OUTCOME_WINNER_ID = 101L;
    private static final long LOSING_BET_WINNER_ID = 102L;
    private static final long WIN_BET_ID = 1L;
    private static final long LOSE_BET_ID = 2L;
    private static final long WIN_BET_USER_ID = 1001L;
    private static final long LOSE_BET_USER_ID = 1002L;
    private static final BigDecimal WIN_BET_AMOUNT = BigDecimal.valueOf(25);
    private static final BigDecimal LOSE_BET_AMOUNT = BigDecimal.valueOf(40);
    private static final int SENT_SETTLEMENTS_COUNT = 2;
    private static final int WIN_MESSAGE_INDEX = 0;
    private static final int LOSE_MESSAGE_INDEX = 1;

    @Mock
    private BetRepository betRepository;

    @Mock
    private RocketMqSettlementProducer settlementMessagePublisher;

    @Mock
    private MatcherMetrics matcherMetrics;

    private BetMatchingService betMatchingService;

    @BeforeEach
    void setUp() {
        betMatchingService = new BetMatchingService(betRepository, settlementMessagePublisher, matcherMetrics);
    }

    @Test
    void processShouldDoNothingWhenNoOpenBets() {
        EventOutcomeMessage outcome = new EventOutcomeMessage(
                EVENT_ID,
                EVENT_NAME,
                WINNING_OUTCOME_WINNER_ID,
                Instant.now()
        );
        when(betRepository.findByEventIdAndSentToSettleAtIsNull(EVENT_ID)).thenReturn(List.of());

        betMatchingService.process(outcome);

        verify(settlementMessagePublisher, never()).send(org.mockito.ArgumentMatchers.any());
        verify(betRepository, never()).saveAll(anyList());
        verify(matcherMetrics, never()).incrementBetsMatched();
        verify(matcherMetrics, never()).incrementSettlementsSent();
    }

    @Test
    void processShouldSendSettlementForEachOpenBet() {
        EventOutcomeMessage outcome = new EventOutcomeMessage(
                EVENT_ID,
                EVENT_NAME,
                WINNING_OUTCOME_WINNER_ID,
                Instant.now()
        );
        Bet betWin = Bet.builder()
                .id(WIN_BET_ID)
                .userId(WIN_BET_USER_ID)
                .eventId(EVENT_ID)
                .eventMarketId(EVENT_MARKET_ID)
                .eventWinnerId(WINNING_OUTCOME_WINNER_ID)
                .betAmount(WIN_BET_AMOUNT)
                .build();
        Bet betLose = Bet.builder()
                .id(LOSE_BET_ID)
                .userId(LOSE_BET_USER_ID)
                .eventId(EVENT_ID)
                .eventMarketId(EVENT_MARKET_ID)
                .eventWinnerId(LOSING_BET_WINNER_ID)
                .betAmount(LOSE_BET_AMOUNT)
                .build();
        when(betRepository.findByEventIdAndSentToSettleAtIsNull(EVENT_ID)).thenReturn(List.of(betWin, betLose));

        betMatchingService.process(outcome);

        ArgumentCaptor<BetSettlementMessage> messageCaptor = ArgumentCaptor.forClass(BetSettlementMessage.class);
        verify(settlementMessagePublisher, times(SENT_SETTLEMENTS_COUNT)).send(messageCaptor.capture());
        assertThat(messageCaptor.getAllValues()).hasSize(SENT_SETTLEMENTS_COUNT);
        assertThat(messageCaptor.getAllValues().get(WIN_MESSAGE_INDEX).isWin()).isTrue();
        assertThat(messageCaptor.getAllValues().get(LOSE_MESSAGE_INDEX).isWin()).isFalse();

        assertThat(betWin.getSentToSettleAt()).isNotNull();
        assertThat(betLose.getSentToSettleAt()).isNotNull();

        verify(betRepository).saveAll(List.of(betWin, betLose));
        verify(matcherMetrics, times(SENT_SETTLEMENTS_COUNT)).incrementBetsMatched();
        verify(matcherMetrics, times(SENT_SETTLEMENTS_COUNT)).incrementSettlementsSent();
    }
}
