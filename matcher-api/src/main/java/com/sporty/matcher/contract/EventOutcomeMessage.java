package com.sporty.matcher.contract;

import java.time.Instant;

public record EventOutcomeMessage(
        Long eventId,
        String eventName,
        Long eventWinnerId,
        Instant publishedAt
) {
}
