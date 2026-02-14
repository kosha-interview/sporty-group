package com.sporty.ingestion.service;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;
import com.sporty.ingestion.metrics.IngestionMetrics;
import com.sporty.matcher.contract.EventOutcomeMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
@RequiredArgsConstructor
public class EventOutcomePublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final IngestionMetrics ingestionMetrics;
    @Value("${app.kafka.event-outcomes-topic}")
    private String eventOutcomesTopic;

    public String publish(IngestionEventOutcomeRequest request) {
        EventOutcomeMessage message = new EventOutcomeMessage(request.eventId(), request.eventName(), request.eventWinnerId(), Instant.now());
        String payload = objectMapper.writeValueAsString(message);
        kafkaTemplate.send(eventOutcomesTopic, String.valueOf(message.eventId()), payload);
        ingestionMetrics.incrementPublishedEventOutcomes();
        log.info("Published event outcome to Kafka topic={} eventId={}", eventOutcomesTopic, message.eventId());
        return eventOutcomesTopic;
    }
}
