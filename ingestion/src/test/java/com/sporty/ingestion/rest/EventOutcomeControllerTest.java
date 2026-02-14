package com.sporty.ingestion.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;
import com.sporty.ingestion.service.EventOutcomePublisher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class EventOutcomeControllerTest {

    @Mock
    private EventOutcomePublisher eventOutcomePublisher;

    @Test
    void publishShouldReturnAcceptedResponse() {
        EventOutcomeController controller = new EventOutcomeController(eventOutcomePublisher);
        IngestionEventOutcomeRequest request = new IngestionEventOutcomeRequest(2L, "Team C vs Team D", 3L);
        when(eventOutcomePublisher.publish(request)).thenReturn("event-outcomes");

        ResponseEntity<EventOutcomeController.PublishResponse> response = controller.publish(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("queued");
        assertThat(response.getBody().topic()).isEqualTo("event-outcomes");
        assertThat(response.getBody().eventId()).isEqualTo(2L);
        verify(eventOutcomePublisher).publish(request);
    }

    @Test
    void publishShouldPropagateRuntimeExceptionWhenPublisherFails() {
        EventOutcomeController controller = new EventOutcomeController(eventOutcomePublisher);
        IngestionEventOutcomeRequest request = new IngestionEventOutcomeRequest(2L, "Team C vs Team D", 3L);
        RuntimeException exception = new RuntimeException("publisher failed");
        when(eventOutcomePublisher.publish(request)).thenThrow(exception);

        assertThatThrownBy(() -> controller.publish(request))
                .isSameAs(exception);

        verify(eventOutcomePublisher).publish(request);
    }
}
