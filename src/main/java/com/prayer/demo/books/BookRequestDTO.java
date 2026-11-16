package com.prayer.demo.books;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookRequestDTO(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 255) String author,
        String description,
        @Size(max = 64) String language,
        @Size(max = 2048) String coverImageUrl,
        @Size(max = 1024) String source,
        @Size(max = 255) String license,
        String attribution,
        BookPublicationStatus publicationStatus) {
}
