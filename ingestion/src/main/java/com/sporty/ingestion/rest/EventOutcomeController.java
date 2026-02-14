package com.sporty.ingestion.rest;

import com.sporty.ingestion.contract.IngestionEndpoints;
import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;
import com.sporty.ingestion.service.EventOutcomePublisher;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(IngestionEndpoints.EVENT_OUTCOMES)
@RequiredArgsConstructor
public class EventOutcomeController {

    private final EventOutcomePublisher eventOutcomePublisher;

    @PostMapping
    public ResponseEntity<PublishResponse> publish(@Valid @RequestBody IngestionEventOutcomeRequest request) {
        String topic = eventOutcomePublisher.publish(request);
        return ResponseEntity.accepted()
                .body(new PublishResponse("queued", topic, request.eventId()));
    }

    public record PublishResponse(String status, String topic, Long eventId) {
    }
}
