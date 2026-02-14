package com.sporty.matcher.service;

import com.sporty.matcher.db.model.Bet;
import com.sporty.matcher.metrics.MatcherMetrics;
import com.sporty.settlement.contract.BetSettlementMessage;
import com.sporty.matcher.contract.EventOutcomeMessage;
import com.sporty.matcher.messaging.RocketMqSettlementProducer;
import com.sporty.matcher.db.repository.BetRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class BetMatchingService {

    private final BetRepository betRepository;
    private final RocketMqSettlementProducer settlementProducer;
    private final MatcherMetrics matcherMetrics;

    @Transactional
    public void process(EventOutcomeMessage eventOutcome) {
        List<Bet> bets = betRepository.findByEventIdAndSentToSettleAtIsNull(eventOutcome.eventId());
        if (bets.isEmpty()) {
            log.info("No unsettled bets found for eventId={}", eventOutcome.eventId());
            return;
        }

        for (Bet bet : bets) {
            Instant sentAt = Instant.now();
            boolean isWin = bet.getEventWinnerId().equals(eventOutcome.eventWinnerId());
            BetSettlementMessage settlementMessage = new BetSettlementMessage(
                    bet.getId(),
                    bet.getUserId(),
                    bet.getEventId(),
                    bet.getEventMarketId(),
                    bet.getEventWinnerId(),
                    eventOutcome.eventWinnerId(),
                    bet.getBetAmount(),
                    isWin,
                    sentAt
            );
            settlementProducer.send(settlementMessage);
            matcherMetrics.incrementBetsMatched();
            matcherMetrics.incrementSettlementsSent();
            bet.markSentToSettleAt(sentAt);
        }

        betRepository.saveAll(bets);
        log.info("Processed eventId={} and sent {} settlement messages", eventOutcome.eventId(), bets.size());
    }
}
