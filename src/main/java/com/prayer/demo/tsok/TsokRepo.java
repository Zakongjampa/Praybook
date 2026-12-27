package com.prayer.demo.tsok;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TsokRepo extends JpaRepository<Tsok, Long> {
    long countByOwnerId(Long ownerId);

    @EntityGraph(attributePaths = {"entries", "entries.prayer", "entries.book"})
    Optional<Tsok> findByShareTokenHash(String shareTokenHash);
}
