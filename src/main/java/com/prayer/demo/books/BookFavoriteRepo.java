package com.prayer.demo.books;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookFavoriteRepo extends JpaRepository<BookFavorite, Long> {
    boolean existsByUserIdAndBookId(Long userId, Long bookId);

    Optional<BookFavorite> findByUserIdAndBookId(Long userId, Long bookId);

    @Query("""
            select favorite from BookFavorite favorite
            join fetch favorite.book book
            where favorite.user.id = :userId
              and book.publicationStatus = :status
            order by favorite.createdAt desc, book.id desc
            """)
    List<BookFavorite> findVisibleByUserId(
            @Param("userId") Long userId,
            @Param("status") BookPublicationStatus status);

    @Query("""
            select favorite.book.id from BookFavorite favorite
            join favorite.book book
            where favorite.user.id = :userId
              and book.publicationStatus = :status
            order by favorite.createdAt desc, book.id desc
            """)
    List<Long> findVisibleBookIdsByUserId(
            @Param("userId") Long userId,
            @Param("status") BookPublicationStatus status);
}
