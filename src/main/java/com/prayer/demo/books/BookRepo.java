package com.prayer.demo.books;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepo extends JpaRepository<Book, Long> {
    @Query("""
            select b from Book b
            where b.publicationStatus = :status
              and (:query is null
                   or lower(b.title) like lower(concat('%', :query, '%'))
                   or lower(b.author) like lower(concat('%', :query, '%')))
            """)
    Page<Book> searchByStatus(
            @Param("status") BookPublicationStatus status,
            @Param("query") String query,
            Pageable pageable);

    @Query("select b from Book b where b.id = :id and b.publicationStatus = :status")
    java.util.Optional<Book> findByIdAndStatus(
            @Param("id") Long id,
            @Param("status") BookPublicationStatus status);
}
