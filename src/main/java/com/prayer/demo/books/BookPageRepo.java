package com.prayer.demo.books;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookPageRepo extends JpaRepository<BookPage, Long> {
    Optional<BookPage> findByBookIdAndPageNumber(Long bookId, int pageNumber);

    boolean existsByBookIdAndPageNumber(Long bookId, int pageNumber);

    @Query("""
            select p from BookPage p join p.book b
            where b.id = :bookId and b.publicationStatus = :status
            order by p.pageNumber asc
            """)
    Page<BookPage> findPublishedPages(
            @Param("bookId") Long bookId,
            @Param("status") BookPublicationStatus status,
            Pageable pageable);

    Page<BookPage> findByBookId(Long bookId, Pageable pageable);

    Optional<BookPage> findFirstByBookIdAndPageNumberLessThanOrderByPageNumberDesc(Long bookId, int pageNumber);

    Optional<BookPage> findFirstByBookIdAndPageNumberGreaterThanOrderByPageNumberAsc(Long bookId, int pageNumber);
}
