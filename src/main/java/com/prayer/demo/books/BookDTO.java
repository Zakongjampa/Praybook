package com.prayer.demo.books;

import java.time.LocalDateTime;

public record BookDTO(
        Long id,
        String title,
        String author,
        String description,
        String language,
        String coverImageUrl,
        String source,
        String license,
        String attribution,
        BookPublicationStatus publicationStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
