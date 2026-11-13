package com.prayer.demo.tsok;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TsokRepo extends JpaRepository<Tsok, Long> {
    @EntityGraph(attributePaths = {"entries", "entries.prayer"})
    Optional<Tsok> findByShareTokenHash(String shareTokenHash);
}
