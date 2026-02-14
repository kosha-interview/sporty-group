package com.sporty.settlement.service;

import com.sporty.settlement.metrics.SettlementMetrics;
import com.sporty.settlement.contract.BetSettlementMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class BetSettlementService {

    private final SettlementMetrics settlementMetrics;

    public void settle(BetSettlementMessage message) {
        if (message.isWin()) {
            settlementMetrics.incrementSettlementWin();
            log.info("Settled bet betId={} result=WIN", message.betId());
        } else {
            settlementMetrics.incrementSettlementLose();
            log.info("Settled bet betId={} result=LOSE", message.betId());
        }
    }
}
