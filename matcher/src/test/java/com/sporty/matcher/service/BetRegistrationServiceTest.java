package com.sporty.matcher.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sporty.matcher.contract.MatcherBetRequest;
import com.sporty.matcher.db.model.Bet;
import com.sporty.matcher.metrics.MatcherMetrics;
import com.sporty.matcher.db.repository.BetRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BetRegistrationServiceTest {

    private static final long FIRST_USER_ID = 1001L;
    private static final long SECOND_USER_ID = 1002L;
    private static final long EVENT_ID = 1L;
    private static final long EVENT_MARKET_ID = 1L;
    private static final long FIRST_EVENT_WINNER_ID = 101L;
    private static final long SECOND_EVENT_WINNER_ID = 102L;
    private static final BigDecimal FIRST_BET_AMOUNT = BigDecimal.valueOf(50);
    private static final BigDecimal SECOND_BET_AMOUNT = BigDecimal.valueOf(70);
    private static final long FIRST_GENERATED_BET_ID = 42L;
    private static final long SECOND_GENERATED_BET_ID = 43L;
    private static final int BATCH_SIZE = 2;

    @Mock
    private BetRepository betRepository;

    @Mock
    private MatcherMetrics matcherMetrics;

    private BetRegistrationService betRegistrationService;

    @BeforeEach
    void setUp() {
        betRegistrationService = new BetRegistrationService(betRepository, matcherMetrics);
    }

    @Test
    void registerAllShouldGenerateBetIdsAfterBatchSave() {
        MatcherBetRequest firstRequest = new MatcherBetRequest(
                FIRST_USER_ID,
                EVENT_ID,
                EVENT_MARKET_ID,
                FIRST_EVENT_WINNER_ID,
                FIRST_BET_AMOUNT
        );
        MatcherBetRequest secondRequest = new MatcherBetRequest(
                SECOND_USER_ID,
                EVENT_ID,
                EVENT_MARKET_ID,
                SECOND_EVENT_WINNER_ID,
                SECOND_BET_AMOUNT
        );
        List<MatcherBetRequest> requests = List.of(firstRequest, secondRequest);

        when(betRepository.saveAll(any())).thenReturn(List.of(
                Bet.builder()
                        .id(FIRST_GENERATED_BET_ID)
                        .userId(FIRST_USER_ID)
                        .eventId(EVENT_ID)
                        .eventMarketId(EVENT_MARKET_ID)
                        .eventWinnerId(FIRST_EVENT_WINNER_ID)
                        .betAmount(FIRST_BET_AMOUNT)
                        .build(),
                Bet.builder()
                        .id(SECOND_GENERATED_BET_ID)
                        .userId(SECOND_USER_ID)
                        .eventId(EVENT_ID)
                        .eventMarketId(EVENT_MARKET_ID)
                        .eventWinnerId(SECOND_EVENT_WINNER_ID)
                        .betAmount(SECOND_BET_AMOUNT)
                        .build()
        ));

        List<Long> generatedBetIds = betRegistrationService.registerAll(requests);

        assertThat(generatedBetIds).containsExactly(FIRST_GENERATED_BET_ID, SECOND_GENERATED_BET_ID);

        ArgumentCaptor<List<Bet>> betCaptor = ArgumentCaptor.forClass(List.class);
        verify(betRepository).saveAll(betCaptor.capture());
        List<Bet> savedBets = betCaptor.getValue();
        assertThat(savedBets).hasSize(BATCH_SIZE);
        assertThat(savedBets.get(0).getSentToSettleAt()).isNull();
        assertThat(savedBets.get(1).getSentToSettleAt()).isNull();

        verify(matcherMetrics, times(BATCH_SIZE)).incrementBetsReceived();
    }
}
