package com.sporty.matcher.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MatcherMetrics {

    private static final String BETS_RECEIVED = "bets_received";
    private static final String EVENT_OUTCOMES_CONSUMED = "event_outcomes_consumed";
    private static final String BETS_MATCHED = "bets_matched";
    private static final String SETTLEMENTS_SENT = "settlements_sent";

    private final MeterRegistry meterRegistry;
    private Counter betsReceivedCounter;
    private Counter eventOutcomesConsumedCounter;
    private Counter betsMatchedCounter;
    private Counter settlementsSentCounter;

    @PostConstruct
    void initCounters() {
        this.betsReceivedCounter = Counter.builder(BETS_RECEIVED)
                .description("Total number of bets received by matcher")
                .register(meterRegistry);
        this.eventOutcomesConsumedCounter = Counter.builder(EVENT_OUTCOMES_CONSUMED)
                .description("Total number of event outcomes consumed from Kafka")
                .register(meterRegistry);
        this.betsMatchedCounter = Counter.builder(BETS_MATCHED)
                .description("Total number of bets matched for settlement")
                .register(meterRegistry);
        this.settlementsSentCounter = Counter.builder(SETTLEMENTS_SENT)
                .description("Total number of settlement messages sent to RocketMQ")
                .register(meterRegistry);
    }

    public void incrementBetsReceived() {
        betsReceivedCounter.increment();
    }

    public void incrementEventOutcomesConsumed() {
        eventOutcomesConsumedCounter.increment();
    }

    public void incrementBetsMatched() {
        betsMatchedCounter.increment();
    }

    public void incrementSettlementsSent() {
        settlementsSentCounter.increment();
    }
}
