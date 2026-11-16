package com.prayer.demo.books;

public final class BookMapper {
    private BookMapper() {
    }

    public static BookDTO toDTO(Book book) {
        return new BookDTO(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getDescription(),
                book.getLanguage(),
                book.getCoverImageUrl(),
                book.getSource(),
                book.getLicense(),
                book.getAttribution(),
                book.getPublicationStatus(),
                book.getCreatedAt(),
                book.getUpdatedAt());
    }

    public static void update(Book book, BookRequestDTO request) {
        book.setTitle(request.title().trim());
        book.setAuthor(trimToNull(request.author()));
        book.setDescription(request.description());
        book.setLanguage(trimToNull(request.language()));
        book.setCoverImageUrl(trimToNull(request.coverImageUrl()));
        book.setSource(trimToNull(request.source()));
        book.setLicense(trimToNull(request.license()));
        book.setAttribution(request.attribution());
        book.setPublicationStatus(request.publicationStatus() == null
                ? BookPublicationStatus.DRAFT
                : request.publicationStatus());
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
