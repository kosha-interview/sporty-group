package com.sporty.generator.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GeneratorMetrics {

    private static final String EVENTS_GENERATED = "events_generated";
    private static final String EVENTS_SENT = "events_sent";
    private static final String EVENTS_FAILED = "events_failed";
    private static final String BETS_GENERATED = "bets_generated";
    private static final String BETS_SENT = "bets_sent";
    private static final String BETS_FAILED = "bets_failed";

    private final MeterRegistry meterRegistry;
    private Counter eventsGeneratedCounter;
    private Counter eventsSentCounter;
    private Counter eventsFailedCounter;
    private Counter betsGeneratedCounter;
    private Counter betsSentCounter;
    private Counter betsFailedCounter;

    @PostConstruct
    void initCounters() {
        this.eventsGeneratedCounter = Counter.builder(EVENTS_GENERATED)
                .description("Total number of events generated")
                .register(meterRegistry);
        this.eventsSentCounter = Counter.builder(EVENTS_SENT)
                .description("Total number of events accepted by ingestion")
                .register(meterRegistry);
        this.eventsFailedCounter = Counter.builder(EVENTS_FAILED)
                .description("Total number of events failed to send")
                .register(meterRegistry);
        this.betsGeneratedCounter = Counter.builder(BETS_GENERATED)
                .description("Total number of bets generated")
                .register(meterRegistry);
        this.betsSentCounter = Counter.builder(BETS_SENT)
                .description("Total number of bets accepted by matcher")
                .register(meterRegistry);
        this.betsFailedCounter = Counter.builder(BETS_FAILED)
                .description("Total number of bets failed to send")
                .register(meterRegistry);
    }

    public void incrementEventsGenerated() {
        eventsGeneratedCounter.increment();
    }

    public void incrementEventsSent() {
        eventsSentCounter.increment();
    }

    public void incrementEventsFailed() {
        eventsFailedCounter.increment();
    }

    public void incrementBetsGenerated() {
        betsGeneratedCounter.increment();
    }

    public void incrementBetsSent() {
        betsSentCounter.increment();
    }

    public void incrementBetsFailed() {
        betsFailedCounter.increment();
    }
}
