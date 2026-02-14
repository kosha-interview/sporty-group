package com.sporty.settlement.contract;

import java.math.BigDecimal;
import java.time.Instant;

public record BetSettlementMessage(
        Long betId,
        Long userId,
        Long eventId,
        Long eventMarketId,
        Long predictedWinnerId,
        Long eventWinnerId,
        BigDecimal betAmount,
        boolean isWin,
        Instant dispatchedAt
) {
}
