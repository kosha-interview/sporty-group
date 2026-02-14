package com.sporty.generator.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.sporty.generator.client.IngestionClient;
import com.sporty.generator.client.MatcherClient;
import com.sporty.generator.config.GeneratorProperties;
import com.sporty.generator.metrics.GeneratorMetrics;
import com.sporty.ingestion.contract.IngestionEventOutcomeRequest;
import com.sporty.matcher.contract.MatcherBetRequest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@ConditionalOnProperty(prefix = "app.generator", name = "enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
@RequiredArgsConstructor
public class EventsAndBetsGeneratorService {

    private static final List<Long> TEAM_IDS = List.of(101L, 102L, 103L, 104L, 105L, 106L);
    private static final Long MARKET_WINNER = 1L;

    private final AtomicLong sequence = new AtomicLong(1L);

    private final GeneratorProperties generatorProperties;
    private final IngestionClient ingestionClient;
    private final MatcherClient matcherClient;
    private final GeneratorMetrics generatorMetrics;

    @Scheduled(
            fixedRateString = "#{1000 / ${app.generator.events-generated-per-second}}"
    )
    public void generateCycle() {
        validateEventsGeneratedMustBePositive();

        Long eventId = sequence.getAndIncrement();
        Long firstTeamId = pickRandomTeam();
        Long secondTeamId = pickDifferentTeam(firstTeamId);
        Long eventWinnerId = ThreadLocalRandom.current().nextBoolean() ? firstTeamId : secondTeamId;
        Long eventLoserId = firstTeamId.equals(eventWinnerId) ? secondTeamId : firstTeamId;
        String eventName = "Team " + firstTeamId + " vs Team " + secondTeamId;

        int betsGeneratedPerEvent = resolveBetsGeneratedPerEvent();
        int betsWonPerEvent = resolveBetsWonPerEvent(betsGeneratedPerEvent);
        int betsLostPerEvent = betsGeneratedPerEvent - betsWonPerEvent;

        generatorMetrics.incrementEventsGenerated();

        List<MatcherBetRequest> bets = new ArrayList<>(betsGeneratedPerEvent);
        for (int index = 0; index < betsWonPerEvent; index++) {
            bets.add(generateBet(eventId, eventWinnerId));
        }
        for (int index = 0; index < betsLostPerEvent; index++) {
            bets.add(generateBet(eventId, eventLoserId));
        }

        for (int index = 0; index < bets.size(); index++) {
            generatorMetrics.incrementBetsGenerated();
        }
        try {
            boolean sent = matcherClient.sendBets(bets);
            if (sent) {
                for (int index = 0; index < bets.size(); index++) {
                    generatorMetrics.incrementBetsSent();
                }
            } else {
                for (int index = 0; index < bets.size(); index++) {
                    generatorMetrics.incrementBetsFailed();
                }
            }
        } catch (Exception exception) {
            for (int index = 0; index < bets.size(); index++) {
                generatorMetrics.incrementBetsFailed();
            }
            log.error("Failed to send generated bets eventId={} betsCount={}", eventId, bets.size(), exception);
        }

        try {
            boolean sent = ingestionClient.sendEventOutcome(new IngestionEventOutcomeRequest(eventId, eventName, eventWinnerId));
            if (sent) {
                generatorMetrics.incrementEventsSent();
                log.info("Generated event sent eventId={} eventWinnerId={}", eventId, eventWinnerId);
            } else {
                generatorMetrics.incrementEventsFailed();
                log.warn("Generated event not accepted eventId={} eventWinnerId={}", eventId, eventWinnerId);
            }
        } catch (Exception exception) {
            generatorMetrics.incrementEventsFailed();
            log.error("Failed to send generated event eventId={}", eventId, exception);
        }
    }

    private MatcherBetRequest generateBet(Long eventId, Long predictedWinnerId) {
        Long userId = ThreadLocalRandom.current().nextLong(1, 1_000_001);
        BigDecimal betAmount = BigDecimal.valueOf(ThreadLocalRandom.current().nextInt(5, 251));

        return new MatcherBetRequest(
                userId,
                eventId,
                MARKET_WINNER,
                predictedWinnerId,
                betAmount
        );
    }

    private int resolveBetsGeneratedPerEvent() {
        int configuredBets = generatorProperties.getBetsGeneratedPerEvent();
        if (configuredBets < 1) {
            throw new IllegalArgumentException(
                    "Configured app.generator.bets-generated-per-event must be greater than 0, got " + configuredBets
            );
        }
        return configuredBets;
    }

    private int resolveBetsWonPerEvent(int betsGeneratedPerEvent) {
        int configuredWins = generatorProperties.getBetsWonPerEvent();
        if (configuredWins < 0) {
            throw new IllegalArgumentException(
                    "Configured app.generator.bets-won-per-event must be greater than or equal to 0, got " + configuredWins
            );
        }
        if (configuredWins > betsGeneratedPerEvent) {
            throw new IllegalArgumentException(
                    "Configured app.generator.bets-won-per-event must be less than or equal to app.generator.bets-generated-per-event, got "
                            + configuredWins + " > " + betsGeneratedPerEvent
            );
        }
        return configuredWins;
    }

    private void validateEventsGeneratedMustBePositive() {
        int configuredEventsPerSecond = generatorProperties.getEventsGeneratedPerSecond();
        if (configuredEventsPerSecond < 1) {
            throw new IllegalArgumentException(
                    "Configured app.generator.events-generated-per-second must be greater than 0, got "
                            + configuredEventsPerSecond
            );
        }
    }

    private Long pickRandomTeam() {
        return TEAM_IDS.get(ThreadLocalRandom.current().nextInt(TEAM_IDS.size()));
    }

    private Long pickDifferentTeam(Long baseTeamId) {
        Long team = baseTeamId;
        while (team.equals(baseTeamId)) {
            team = pickRandomTeam();
        }
        return team;
    }
}
