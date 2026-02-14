package com.sporty.matcher.rest;

import com.sporty.matcher.contract.MatcherEndpoints;
import com.sporty.matcher.contract.MatcherBetRequest;
import com.sporty.matcher.service.BetRegistrationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(MatcherEndpoints.BETS)
@RequiredArgsConstructor
public class BetController {

    private final BetRegistrationService betRegistrationService;

    @PostMapping
    public ResponseEntity<BetRegistrationResponse> register(
            @Valid @RequestBody @NotEmpty List<@Valid MatcherBetRequest> requests
    ) {
        List<Long> generatedBetIds = betRegistrationService.registerAll(requests);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new BetRegistrationResponse("created", generatedBetIds));
    }

    public record BetRegistrationResponse(String status, List<Long> betIds) {
    }
}
