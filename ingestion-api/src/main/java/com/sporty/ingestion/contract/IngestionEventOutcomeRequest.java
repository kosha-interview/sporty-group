package com.sporty.ingestion.contract;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record IngestionEventOutcomeRequest(
        @NotNull @Positive Long eventId,
        @NotBlank String eventName,
        @NotNull @Positive Long eventWinnerId
) {
}
