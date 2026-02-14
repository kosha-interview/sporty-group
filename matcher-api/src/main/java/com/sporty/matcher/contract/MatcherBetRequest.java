package com.sporty.matcher.contract;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record MatcherBetRequest(
        @NotNull @Positive Long userId,
        @NotNull @Positive Long eventId,
        @NotNull @Positive Long eventMarketId,
        @NotNull @Positive Long eventWinnerId,
        @NotNull @DecimalMin("0.01") BigDecimal betAmount
) {
}
