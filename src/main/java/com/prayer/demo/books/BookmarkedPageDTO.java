package com.prayer.demo.books;

import java.time.LocalDateTime;

public record BookmarkedPageDTO(
        Long bookId,
        String bookTitle,
        int pageNumber,
        LocalDateTime createdAt) {
}
