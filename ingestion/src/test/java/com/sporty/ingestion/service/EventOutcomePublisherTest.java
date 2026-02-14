package com.sporty.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;
import com.sporty.ingestion.metrics.IngestionMetrics;
import com.sporty.matcher.contract.EventOutcomeMessage;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class EventOutcomePublisherTest {

    private static final String EVENT_OUTCOMES_TOPIC_FIELD = "eventOutcomesTopic";
    private static final String EVENT_OUTCOMES_TOPIC = "event-outcomes";
    private static final String TEAM_A_VS_TEAM_B = "Team A vs Team B";
    private static final String EVENT_ID_PAYLOAD = "{\"eventId\":1}";

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private IngestionMetrics ingestionMetrics;

    private EventOutcomePublisher eventOutcomePublisher;

    @BeforeEach
    void setUp() {
        eventOutcomePublisher = new EventOutcomePublisher(
                kafkaTemplate,
                objectMapper,
                ingestionMetrics
        );
        ReflectionTestUtils.setField(eventOutcomePublisher, EVENT_OUTCOMES_TOPIC_FIELD, EVENT_OUTCOMES_TOPIC);
    }

    @Test
    void publishShouldSendToKafkaAndIncrementMetric() throws Exception {
        IngestionEventOutcomeRequest request = new IngestionEventOutcomeRequest(1L, TEAM_A_VS_TEAM_B, 10L);
        when(objectMapper.writeValueAsString(any(EventOutcomeMessage.class)))
                .thenReturn(EVENT_ID_PAYLOAD);

        String topic = eventOutcomePublisher.publish(request);

        assertThat(topic).isEqualTo(EVENT_OUTCOMES_TOPIC);
        verify(kafkaTemplate).send(EVENT_OUTCOMES_TOPIC, "1", EVENT_ID_PAYLOAD);
        verify(ingestionMetrics).incrementPublishedEventOutcomes();
    }

    @Test
    void publishShouldPropagateJacksonException() throws Exception {
        IngestionEventOutcomeRequest request = new IngestionEventOutcomeRequest(1L, TEAM_A_VS_TEAM_B, 10L);
        when(objectMapper.writeValueAsString(any(EventOutcomeMessage.class)))
                .thenThrow(new TestJacksonException("cannot serialize"));

        assertThatThrownBy(() -> eventOutcomePublisher.publish(request))
                .isInstanceOf(TestJacksonException.class)
                .hasMessageContaining("cannot serialize");

        verifyNoInteractions(kafkaTemplate);
    }

    private static final class TestJacksonException extends JacksonException {
        private TestJacksonException(String message) {
            super(message);
        }
    }
}
