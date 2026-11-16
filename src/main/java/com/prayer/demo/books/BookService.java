package com.prayer.demo.books;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookService {
    private final BookRepo bookRepo;
    private final BookPageRepo pageRepo;

    public BookService(BookRepo bookRepo, BookPageRepo pageRepo) {
        this.bookRepo = bookRepo;
        this.pageRepo = pageRepo;
    }

    @Transactional(readOnly = true)
    public Page<BookDTO> getPublishedBooks(String query, Pageable pageable) {
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        return bookRepo.searchByStatus(BookPublicationStatus.PUBLISHED, normalizedQuery, pageable)
                .map(BookMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<BookDTO> getAllBooks(Pageable pageable) {
        return bookRepo.findAll(pageable).map(BookMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public BookDTO getBookForAdmin(Long bookId) {
        return BookMapper.toDTO(findBook(bookId));
    }

    @Transactional(readOnly = true)
    public BookDTO getPublishedBook(Long bookId) {
        return BookMapper.toDTO(findPublishedBook(bookId));
    }

    @Transactional
    public BookDTO createBook(BookRequestDTO request) {
        Book book = new Book();
        BookMapper.update(book, request);
        return BookMapper.toDTO(bookRepo.save(book));
    }

    @Transactional
    public BookDTO updateBook(Long bookId, BookRequestDTO request) {
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        BookMapper.update(book, request);
        return BookMapper.toDTO(bookRepo.saveAndFlush(book));
    }

    @Transactional
    public void deleteBook(Long bookId) {
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        bookRepo.delete(book);
    }

    @Transactional(readOnly = true)
    public Page<BookPageSummaryDTO> getPublishedPages(Long bookId, Pageable pageable) {
        findPublishedBook(bookId);
        return pageRepo.findPublishedPages(bookId, BookPublicationStatus.PUBLISHED, pageable)
                .map(page -> new BookPageSummaryDTO(page.getPageNumber()));
    }

    @Transactional(readOnly = true)
    public BookPageDTO getPublishedPage(Long bookId, int pageNumber) {
        findPublishedBook(bookId);
        BookPage page = pageRepo.findByBookIdAndPageNumber(bookId, pageNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book page not found"));
        return toPageDTO(page);
    }

    @Transactional(readOnly = true)
    public Page<BookPageSummaryDTO> getPagesForAdmin(Long bookId, Pageable pageable) {
        findBook(bookId);
        return pageRepo.findByBookId(bookId, pageable).map(page -> new BookPageSummaryDTO(page.getPageNumber()));
    }

    @Transactional(readOnly = true)
    public BookPageDTO getPageForAdmin(Long bookId, int pageNumber) {
        findBook(bookId);
        return pageRepo.findByBookIdAndPageNumber(bookId, pageNumber)
                .map(this::toPageDTO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book page not found"));
    }

    @Transactional
    public BookPageDTO createPage(Long bookId, BookPageRequestDTO request) {
        Book book = findBook(bookId);
        if (pageRepo.existsByBookIdAndPageNumber(bookId, request.pageNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Page number already exists in this book");
        }
        BookPage page = new BookPage();
        page.setBook(book);
        page.setPageNumber(request.pageNumber());
        page.setContent(request.content());
        pageRepo.save(page);
        return toPageDTO(page);
    }

    @Transactional
    public BookPageDTO updatePage(Long bookId, int pageNumber, BookPageRequestDTO request) {
        findBook(bookId);
        BookPage page = pageRepo.findByBookIdAndPageNumber(bookId, pageNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book page not found"));
        if (request.pageNumber() != pageNumber && pageRepo.existsByBookIdAndPageNumber(bookId, request.pageNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Page number already exists in this book");
        }
        page.setPageNumber(request.pageNumber());
        page.setContent(request.content());
        return toPageDTO(page);
    }

    @Transactional
    public void deletePage(Long bookId, int pageNumber) {
        findBook(bookId);
        BookPage page = pageRepo.findByBookIdAndPageNumber(bookId, pageNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book page not found"));
        pageRepo.delete(page);
    }

    private Book findPublishedBook(Long bookId) {
        return bookRepo.findByIdAndStatus(bookId, BookPublicationStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
    }

    private Book findBook(Long bookId) {
        return bookRepo.findById(bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
    }

    private BookPageDTO toPageDTO(BookPage page) {
        Integer previousPageNumber = pageRepo.findFirstByBookIdAndPageNumberLessThanOrderByPageNumberDesc(
                page.getBook().getId(), page.getPageNumber()).map(BookPage::getPageNumber).orElse(null);
        Integer nextPageNumber = pageRepo.findFirstByBookIdAndPageNumberGreaterThanOrderByPageNumberAsc(
                page.getBook().getId(), page.getPageNumber()).map(BookPage::getPageNumber).orElse(null);
        return new BookPageDTO(page.getBook().getId(), page.getPageNumber(), page.getContent(),
                previousPageNumber, nextPageNumber);
    }
}
