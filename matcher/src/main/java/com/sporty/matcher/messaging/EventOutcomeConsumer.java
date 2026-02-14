package com.sporty.matcher.messaging;

import com.sporty.matcher.contract.EventOutcomeMessage;
import com.sporty.matcher.metrics.MatcherMetrics;
import com.sporty.matcher.service.BetMatchingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class EventOutcomeConsumer {

    private final ObjectMapper objectMapper;
    private final BetMatchingService betMatchingService;
    private final MatcherMetrics matcherMetrics;

    @KafkaListener(topics = "${app.kafka.event-outcomes-topic:event-outcomes}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        try {
            EventOutcomeMessage message = objectMapper.readValue(payload, EventOutcomeMessage.class);
            log.info("Received event outcome from Kafka eventId={}", message.eventId());
            matcherMetrics.incrementEventOutcomesConsumed();
            betMatchingService.process(message);
        } catch (Exception exception) {
            log.error("Failed to process event outcome payload={}", payload, exception);
            throw new IllegalStateException("Failed to process Kafka event outcome", exception);
        }
    }
}
