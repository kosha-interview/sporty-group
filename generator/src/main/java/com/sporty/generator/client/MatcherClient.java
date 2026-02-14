package com.sporty.generator.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.sporty.matcher.contract.MatcherBetRequest;
import com.sporty.matcher.contract.MatcherEndpoints;
import java.util.List;

@Component
public class MatcherClient {

    private final RestClient restClient;

    public MatcherClient(@Value("${MATCHER_BASE_URL}") String matcherBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(matcherBaseUrl)
                .build();
    }

    public boolean sendBets(List<MatcherBetRequest> requests) {
        int statusCode = restClient.post()
                .uri(MatcherEndpoints.BETS)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requests)
                .exchange((_, httpResponse) -> httpResponse.getStatusCode().value());
        return (statusCode >= 200 && statusCode < 300) || statusCode == 409;
    }
}
