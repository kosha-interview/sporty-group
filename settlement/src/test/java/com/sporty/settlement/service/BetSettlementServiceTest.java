package com.sporty.settlement.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sporty.settlement.contract.BetSettlementMessage;
import com.sporty.settlement.metrics.SettlementMetrics;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class BetSettlementServiceTest {

    private static final long WIN_BET_ID = 1L;
    private static final long WIN_USER_ID = 1001L;
    private static final long WIN_EVENT_ID = 1L;
    private static final long WIN_EVENT_MARKET_ID = 1L;
    private static final long WIN_EVENT_WINNER_ID = 101L;
    private static final BigDecimal WIN_BET_AMOUNT = BigDecimal.valueOf(20);
    private static final boolean WIN_RESULT = true;

    private static final long LOSE_BET_ID = 2L;
    private static final long LOSE_USER_ID = 1002L;
    private static final long LOSE_EVENT_ID = 2L;
    private static final long LOSE_EVENT_MARKET_ID = 1L;
    private static final long LOSE_EVENT_WINNER_ID = 201L;
    private static final long LOSE_ACTUAL_WINNER_ID = 202L;
    private static final BigDecimal LOSE_BET_AMOUNT = BigDecimal.valueOf(35);
    private static final boolean LOSE_RESULT = false;

    private static final Instant SENT_TO_SETTLE_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final int SINGLE_INCREMENT = 1;

    @Test
    void settleShouldIncrementWinMetricForWinningBet() {
        CountingSettlementMetrics settlementMetrics = new CountingSettlementMetrics();
        BetSettlementService betSettlementService = new BetSettlementService(settlementMetrics);
        BetSettlementMessage message = new BetSettlementMessage(
                WIN_BET_ID,
                WIN_USER_ID,
                WIN_EVENT_ID,
                WIN_EVENT_MARKET_ID,
                WIN_EVENT_WINNER_ID,
                WIN_EVENT_WINNER_ID,
                WIN_BET_AMOUNT,
                WIN_RESULT,
                SENT_TO_SETTLE_AT
        );

        betSettlementService.settle(message);

        assertThat(settlementMetrics.winCount).isEqualTo(SINGLE_INCREMENT);
        assertThat(settlementMetrics.loseCount).isZero();
    }

    @Test
    void settleShouldIncrementLoseMetricForLosingBet() {
        CountingSettlementMetrics settlementMetrics = new CountingSettlementMetrics();
        BetSettlementService betSettlementService = new BetSettlementService(settlementMetrics);
        BetSettlementMessage message = new BetSettlementMessage(
                LOSE_BET_ID,
                LOSE_USER_ID,
                LOSE_EVENT_ID,
                LOSE_EVENT_MARKET_ID,
                LOSE_EVENT_WINNER_ID,
                LOSE_ACTUAL_WINNER_ID,
                LOSE_BET_AMOUNT,
                LOSE_RESULT,
                SENT_TO_SETTLE_AT
        );

        betSettlementService.settle(message);

        assertThat(settlementMetrics.loseCount).isEqualTo(SINGLE_INCREMENT);
        assertThat(settlementMetrics.winCount).isZero();
    }

    private static final class CountingSettlementMetrics extends SettlementMetrics {

        private int winCount;
        private int loseCount;

        private CountingSettlementMetrics() {
            super(new SimpleMeterRegistry());
        }

        @Override
        public void incrementSettlementWin() {
            winCount++;
        }

        @Override
        public void incrementSettlementLose() {
            loseCount++;
        }
    }
}
