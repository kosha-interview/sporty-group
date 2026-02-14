package com.sporty.generator.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sporty.generator.client.IngestionClient;
import com.sporty.generator.client.MatcherClient;
import com.sporty.generator.config.GeneratorProperties;
import com.sporty.generator.metrics.GeneratorMetrics;
import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;
import com.sporty.matcher.contract.MatcherBetRequest;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class EventsAndBetsGeneratorServiceTest {

    @Mock
    private IngestionClient ingestionClient;

    @Mock
    private MatcherClient matcherClient;

    @Mock
    private GeneratorMetrics generatorMetrics;

    private GeneratorProperties generatorProperties;
    private EventsAndBetsGeneratorService generatorService;

    @BeforeEach
    void setUp() {
        generatorProperties = new GeneratorProperties();
        generatorService = new EventsAndBetsGeneratorService(
                generatorProperties,
                ingestionClient,
                matcherClient,
                generatorMetrics
        );
    }

    @Test
    void generateCycleShouldSendEventsAndBetsWhenTargetsAreAvailable() {
        generatorProperties.setBetsGeneratedPerEvent(4);
        generatorProperties.setBetsWonPerEvent(2);
        when(matcherClient.sendBets(anyList())).thenReturn(true);
        when(ingestionClient.sendEventOutcome(any(IngestionEventOutcomeRequest.class))).thenReturn(true);

        generatorService.generateCycle();

        verify(generatorMetrics).incrementEventsGenerated();
        verify(generatorMetrics).incrementEventsSent();
        verify(generatorMetrics, never()).incrementEventsFailed();

        verify(generatorMetrics, times(4)).incrementBetsGenerated();
        verify(generatorMetrics, times(4)).incrementBetsSent();
        verify(generatorMetrics, never()).incrementBetsFailed();

        ArgumentCaptor<List<MatcherBetRequest>> betCaptor = ArgumentCaptor.forClass(List.class);
        verify(matcherClient).sendBets(betCaptor.capture());

        ArgumentCaptor<IngestionEventOutcomeRequest> eventCaptor = ArgumentCaptor.forClass(IngestionEventOutcomeRequest.class);
        verify(ingestionClient).sendEventOutcome(eventCaptor.capture());
        assertThat(eventCaptor.getValue().eventId()).isPositive();
        assertThat(eventCaptor.getValue().eventName()).contains(" vs ");
        assertThat(eventCaptor.getValue().eventWinnerId()).isPositive();

        List<MatcherBetRequest> sentBets = betCaptor.getValue();
        long winningBets = sentBets.stream()
                .filter(bet -> bet.eventWinnerId().equals(eventCaptor.getValue().eventWinnerId()))
                .count();
        assertThat(winningBets).isEqualTo(2);
        assertThat(sentBets.size() - winningBets).isEqualTo(2);
        assertThat(sentBets)
                .allSatisfy(bet -> assertThat(bet.eventId()).isEqualTo(eventCaptor.getValue().eventId()));
    }

    @Test
    void generateCycleShouldCountFailuresWhenTargetsRejectRequests() {
        generatorProperties.setBetsGeneratedPerEvent(2);
        generatorProperties.setBetsWonPerEvent(1);
        when(matcherClient.sendBets(anyList())).thenReturn(false);
        when(ingestionClient.sendEventOutcome(any(IngestionEventOutcomeRequest.class)))
                .thenThrow(new RuntimeException("ingestion down"));

        generatorService.generateCycle();

        verify(generatorMetrics).incrementEventsGenerated();
        verify(generatorMetrics).incrementEventsFailed();
        verify(generatorMetrics, never()).incrementEventsSent();

        verify(generatorMetrics, times(2)).incrementBetsGenerated();
        verify(generatorMetrics, times(2)).incrementBetsFailed();
        verify(generatorMetrics, never()).incrementBetsSent();

        verify(matcherClient).sendBets(anyList());
    }

    @Test
    void generateCycleShouldFailWhenBetsWonPerEventExceedsEventBetsCount() {
        generatorProperties.setBetsGeneratedPerEvent(3);
        generatorProperties.setBetsWonPerEvent(10);

        assertThatThrownBy(() -> generatorService.generateCycle())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bets-won-per-event");

        verify(matcherClient, never()).sendBets(anyList());
        verify(ingestionClient, never()).sendEventOutcome(any(IngestionEventOutcomeRequest.class));
    }

    @Test
    void generateCycleShouldFailWhenEventsGeneratedPerSecondNotPositive() {
        generatorProperties.setEventsGeneratedPerSecond(0);
        generatorProperties.setBetsGeneratedPerEvent(3);
        generatorProperties.setBetsWonPerEvent(1);

        assertThatThrownBy(() -> generatorService.generateCycle())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("events-generated-per-second");

        verify(generatorMetrics, never()).incrementEventsGenerated();
        verify(matcherClient, never()).sendBets(anyList());
        verify(ingestionClient, never()).sendEventOutcome(any(IngestionEventOutcomeRequest.class));
    }

    @Test
    void generateCycleShouldFailWhenBetsGeneratedPerEventNotPositive() {
        generatorProperties.setEventsGeneratedPerSecond(4);
        generatorProperties.setBetsGeneratedPerEvent(0);
        generatorProperties.setBetsWonPerEvent(0);

        assertThatThrownBy(() -> generatorService.generateCycle())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bets-generated-per-event");

        verify(generatorMetrics, never()).incrementEventsGenerated();
        verify(matcherClient, never()).sendBets(anyList());
        verify(ingestionClient, never()).sendEventOutcome(any(IngestionEventOutcomeRequest.class));
    }

    @Test
    void generateCycleShouldFailWhenBetsWonPerEventIsNegative() {
        generatorProperties.setEventsGeneratedPerSecond(4);
        generatorProperties.setBetsGeneratedPerEvent(3);
        generatorProperties.setBetsWonPerEvent(-1);

        assertThatThrownBy(() -> generatorService.generateCycle())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bets-won-per-event");

        verify(generatorMetrics, never()).incrementEventsGenerated();
        verify(matcherClient, never()).sendBets(anyList());
        verify(ingestionClient, never()).sendEventOutcome(any(IngestionEventOutcomeRequest.class));
    }
}
