package com.sporty.matcher.service;

import com.sporty.matcher.contract.MatcherBetRequest;
import com.sporty.matcher.db.model.Bet;
import com.sporty.matcher.metrics.MatcherMetrics;
import com.sporty.matcher.db.repository.BetRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BetRegistrationService {

    private final BetRepository betRepository;
    private final MatcherMetrics matcherMetrics;

    @Transactional
    public List<Long> registerAll(List<MatcherBetRequest> requests) {
        List<Bet> betsToSave = requests.stream()
                .map(request -> Bet.builder()
                        .userId(request.userId())
                        .eventId(request.eventId())
                        .eventMarketId(request.eventMarketId())
                        .eventWinnerId(request.eventWinnerId())
                        .betAmount(request.betAmount())
                        .build())
                .toList();

        List<Bet> savedBets = betRepository.saveAll(betsToSave);
        for (int index = 0; index < savedBets.size(); index++) {
            matcherMetrics.incrementBetsReceived();
        }
        return savedBets.stream()
                .map(Bet::getId)
                .toList();
    }
}
