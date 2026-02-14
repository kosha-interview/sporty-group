package com.sporty.ingestion.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IngestionMetrics {

    private static final String EVENT_OUTCOMES_PUBLISHED = "event_outcomes_published";

    private final MeterRegistry meterRegistry;
    private Counter eventOutcomesPublishedCounter;

    @PostConstruct
    void initCounters() {
        this.eventOutcomesPublishedCounter = Counter.builder(EVENT_OUTCOMES_PUBLISHED)
                .description("Total number of event outcomes published to Kafka")
                .register(meterRegistry);
    }

    public void incrementPublishedEventOutcomes() {
        eventOutcomesPublishedCounter.increment();
    }
}
