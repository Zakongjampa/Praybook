package com.prayer.demo.tsok;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TsokRepo extends JpaRepository<Tsok, Long> {
    long countByOwnerId(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Tsok> findByOwnerIdOrderByIdDesc(Long ownerId);

    Optional<Tsok> findByOwnerShareToken(String ownerShareToken);

    @EntityGraph(attributePaths = {"entries", "entries.prayer", "entries.book"})
    Optional<Tsok> findByShareTokenHash(String shareTokenHash);
}
