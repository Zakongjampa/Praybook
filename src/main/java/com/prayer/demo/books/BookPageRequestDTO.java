package com.prayer.demo.books;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record BookPageRequestDTO(
        @Min(1) int pageNumber,
        @NotBlank @MaxUtf8Bytes(max = 65_535) String content) {
}
