package com.sporty.generator.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.sporty.ingestion.contract.IngestionEndpoints;
import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;

@Component
public class IngestionClient {

    private final RestClient restClient;

    public IngestionClient(@Value("${INGESTION_BASE_URL}") String ingestionBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(ingestionBaseUrl)
                .build();
    }

    public boolean sendEventOutcome(IngestionEventOutcomeRequest request) {
        int statusCode = restClient.post()
                .uri(IngestionEndpoints.EVENT_OUTCOMES)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .exchange((_, httpResponse) -> httpResponse.getStatusCode().value());
        return statusCode >= 200 && statusCode < 300;
    }
}
