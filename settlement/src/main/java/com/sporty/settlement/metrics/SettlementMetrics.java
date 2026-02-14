package com.sporty.settlement.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SettlementMetrics {

    private static final String SETTLEMENTS_CONSUMED = "settlements_consumed";
    private static final String SETTLEMENTS_WIN = "settlements_win";
    private static final String SETTLEMENTS_LOSE = "settlements_lose";
    private static final String SETTLEMENTS_REDELIVERED = "settlements_redelivered";

    private final MeterRegistry meterRegistry;
    private Counter settlementConsumedCounter;
    private Counter settlementWinCounter;
    private Counter settlementLoseCounter;
    private Counter settlementRedeliveredCounter;

    @PostConstruct
    void initCounters() {
        this.settlementConsumedCounter = Counter.builder(SETTLEMENTS_CONSUMED)
                .description("Total number of settlement messages consumed")
                .register(meterRegistry);
        this.settlementWinCounter = Counter.builder(SETTLEMENTS_WIN)
                .description("Total number of winning settled bets")
                .register(meterRegistry);
        this.settlementLoseCounter = Counter.builder(SETTLEMENTS_LOSE)
                .description("Total number of losing settled bets")
                .register(meterRegistry);
        this.settlementRedeliveredCounter = Counter.builder(SETTLEMENTS_REDELIVERED)
                .description("Total number of redelivered settlement messages")
                .register(meterRegistry);
    }

    public void incrementSettlementConsumed() {
        settlementConsumedCounter.increment();
    }

    public void incrementSettlementWin() {
        settlementWinCounter.increment();
    }

    public void incrementSettlementLose() {
        settlementLoseCounter.increment();
    }

    public void incrementSettlementRedelivered() {
        settlementRedeliveredCounter.increment();
    }
}
