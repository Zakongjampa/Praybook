package com.prayer.demo.books;

public record BookPageDTO(
        Long bookId,
        int pageNumber,
        String content,
        Integer previousPageNumber,
        Integer nextPageNumber) {
}
