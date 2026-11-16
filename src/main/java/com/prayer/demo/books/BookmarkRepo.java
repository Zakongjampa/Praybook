package com.prayer.demo.books;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookmarkRepo extends JpaRepository<Bookmark, Long> {
    Optional<Bookmark> findByUserIdAndBookPageId(Long userId, Long bookPageId);

    @Query(value = """
            select bm from Bookmark bm
            join fetch bm.bookPage bp
            join fetch bp.book b
            where bm.user.id = :userId and b.publicationStatus = :status
            """,
            countQuery = """
                    select count(bm) from Bookmark bm
                    join bm.bookPage bp
                    join bp.book b
                    where bm.user.id = :userId and b.publicationStatus = :status
                    """)
    Page<Bookmark> findVisibleForUser(
            @Param("userId") Long userId,
            @Param("status") BookPublicationStatus status,
            Pageable pageable);
}
