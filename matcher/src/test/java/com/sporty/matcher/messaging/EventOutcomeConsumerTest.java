package com.sporty.matcher.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.sporty.matcher.contract.EventOutcomeMessage;
import com.sporty.matcher.metrics.MatcherMetrics;
import com.sporty.matcher.service.BetMatchingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class EventOutcomeConsumerTest {

    @Mock
    private BetMatchingService betMatchingService;

    @Mock
    private MatcherMetrics matcherMetrics;

    private EventOutcomeConsumer eventOutcomeConsumer;

    @BeforeEach
    void setUp() {
        eventOutcomeConsumer = new EventOutcomeConsumer(new ObjectMapper(), betMatchingService, matcherMetrics);
    }

    @Test
    void consumeShouldParsePayloadAndInvokeService() {
        String payload = """
                {
                  \"eventId\": 10,
                  \"eventName\": \"Team A vs Team B\",
                  \"eventWinnerId\": 101
                }
                """;

        eventOutcomeConsumer.consume(payload);

        ArgumentCaptor<EventOutcomeMessage> messageCaptor = ArgumentCaptor.forClass(EventOutcomeMessage.class);
        verify(betMatchingService).process(messageCaptor.capture());
        assertThat(messageCaptor.getValue().eventId()).isEqualTo(10L);
        assertThat(messageCaptor.getValue().eventWinnerId()).isEqualTo(101L);
        verify(matcherMetrics).incrementEventOutcomesConsumed();
    }

    @Test
    void consumeShouldThrowWhenPayloadIsInvalid() {
        assertThatThrownBy(() -> eventOutcomeConsumer.consume("not-json"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to process Kafka event outcome");

        verify(betMatchingService, never()).process(org.mockito.ArgumentMatchers.any());
        verify(matcherMetrics, never()).incrementEventOutcomesConsumed();
    }
}
