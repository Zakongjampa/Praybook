package com.prayer.demo.tsok;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TsokLikeRepo extends JpaRepository<TsokLike, Long> {
    boolean existsByParticipantAndPrayer(TsokParticipant participant,
            com.prayer.demo.prayers.Prayer prayer);
}
