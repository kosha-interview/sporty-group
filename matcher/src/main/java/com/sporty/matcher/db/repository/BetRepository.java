package com.sporty.matcher.db.repository;

import com.sporty.matcher.db.model.Bet;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BetRepository extends JpaRepository<Bet, Long> {

    List<Bet> findByEventIdAndSentToSettleAtIsNull(Long eventId);
}
