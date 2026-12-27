package com.prayer.demo.tsok;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TsokEntryRepo extends JpaRepository<TsokEntry, Long> {
    boolean existsByBook_Id(Long bookId);
}
