package com.prayer.demo.tsok;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TsokParticipantRepo extends JpaRepository<TsokParticipant, Long> {
    Optional<TsokParticipant> findByTokenHashAndTsokShareTokenHash(String tokenHash, String shareTokenHash);
}
