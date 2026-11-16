package com.prayer.demo.books;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@Tag(name = "Books", description = "Browse published books and read their individually addressable pages.")
public class BookController {
    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/api/v1/books")
    @Operation(summary = "List published books", description = "Public, paginated catalog; optionally search by title or author.")
    public Page<BookDTO> getPublishedBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String query) {
        return bookService.getPublishedBooks(query, pageable(page, size, Sort.by("title").ascending()));
    }

    @GetMapping("/api/v1/books/{bookId}")
    @Operation(summary = "Get a published book", description = "Public. Draft books are not exposed.")
    public BookDTO getPublishedBook(@PathVariable Long bookId) {
        return bookService.getPublishedBook(bookId);
    }

    @GetMapping("/api/v1/books/{bookId}/pages")
    @Operation(summary = "List pages in a published book", description = "Public, paginated page-number list.")
    public Page<BookPageSummaryDTO> getPublishedPages(
            @PathVariable Long bookId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return bookService.getPublishedPages(
                bookId, pageable(page, size, Sort.by("pageNumber").ascending()));
    }

    @GetMapping("/api/v1/books/{bookId}/pages/{pageNumber}")
    @Operation(summary = "Read a page", description = "Public. Response includes the nearest previous and next page numbers.")
    public BookPageDTO getPublishedPage(@PathVariable Long bookId, @PathVariable int pageNumber) {
        requirePositivePageNumber(pageNumber);
        return bookService.getPublishedPage(bookId, pageNumber);
    }

    @GetMapping("/api/v1/admin/books")
    @Operation(summary = "List all books (admin)", description = "Lists both draft and published books.")
    @SecurityRequirement(name = "bearerAuth")
    public Page<BookDTO> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return bookService.getAllBooks(pageable(page, size, Sort.by("title").ascending()));
    }

    @GetMapping("/api/v1/admin/books/{bookId}")
    @Operation(summary = "Get a book including draft metadata (admin)", description =
            "Input: bookId in the path. Output: book metadata regardless of publication status.")
    @SecurityRequirement(name = "bearerAuth")
    public BookDTO getBookForAdmin(@PathVariable Long bookId) {
        return bookService.getBookForAdmin(bookId);
    }

    @PostMapping("/api/v1/admin/books")
    @Operation(summary = "Create a book (admin)", description = "New books default to DRAFT. Set publicationStatus to PUBLISHED to publish.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<BookDTO> createBook(@Valid @RequestBody BookRequestDTO request) {
        BookDTO created = bookService.createBook(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/api/v1/admin/books/{bookId}")
    @Operation(summary = "Update or publish a book (admin)", description =
            "Input: complete book metadata. Set publicationStatus to PUBLISHED to make the book publicly readable.")
    @SecurityRequirement(name = "bearerAuth")
    public BookDTO updateBook(@PathVariable Long bookId, @Valid @RequestBody BookRequestDTO request) {
        return bookService.updateBook(bookId, request);
    }

    @DeleteMapping("/api/v1/admin/books/{bookId}")
    @Operation(summary = "Delete a book and its pages and bookmarks (admin)", description =
            "Input: bookId in the path. Output: 204 No Content; associated pages and bookmarks are deleted.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deleteBook(@PathVariable Long bookId) {
        bookService.deleteBook(bookId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/admin/books/{bookId}/pages")
    @Operation(summary = "List pages in a book (admin)", description =
            "Inputs: bookId and optional page/size. Output: a paginated, ordered list of page numbers.")
    @SecurityRequirement(name = "bearerAuth")
    public Page<BookPageSummaryDTO> getPagesForAdmin(
            @PathVariable Long bookId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return bookService.getPagesForAdmin(bookId, pageable(page, size, Sort.by("pageNumber").ascending()));
    }

    @GetMapping("/api/v1/admin/books/{bookId}/pages/{pageNumber}")
    @Operation(summary = "Get a page including draft content (admin)", description =
            "Inputs: bookId and pageNumber. Output: page content and adjacent page numbers.")
    @SecurityRequirement(name = "bearerAuth")
    public BookPageDTO getPageForAdmin(@PathVariable Long bookId, @PathVariable int pageNumber) {
        requirePositivePageNumber(pageNumber);
        return bookService.getPageForAdmin(bookId, pageNumber);
    }

    @PostMapping("/api/v1/admin/books/{bookId}/pages")
    @Operation(summary = "Add a page (admin)", description = "Page content is stored as Markdown; raw HTML is not a trusted rendering format.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<BookPageDTO> createPage(
            @PathVariable Long bookId,
            @Valid @RequestBody BookPageRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.createPage(bookId, request));
    }

    @PutMapping("/api/v1/admin/books/{bookId}/pages/{pageNumber}")
    @Operation(summary = "Update a page and/or its page number (admin)", description =
            "Inputs: bookId, current pageNumber, and JSON pageNumber/content. Output: updated page.")
    @SecurityRequirement(name = "bearerAuth")
    public BookPageDTO updatePage(
            @PathVariable Long bookId,
            @PathVariable int pageNumber,
            @Valid @RequestBody BookPageRequestDTO request) {
        requirePositivePageNumber(pageNumber);
        return bookService.updatePage(bookId, pageNumber, request);
    }

    @DeleteMapping("/api/v1/admin/books/{bookId}/pages/{pageNumber}")
    @Operation(summary = "Delete a page and its bookmarks (admin)", description =
            "Inputs: bookId and pageNumber. Output: 204 No Content; bookmarks on the page are deleted.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deletePage(@PathVariable Long bookId, @PathVariable int pageNumber) {
        requirePositivePageNumber(pageNumber);
        bookService.deletePage(bookId, pageNumber);
        return ResponseEntity.noContent().build();
    }

    private Pageable pageable(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100");
        }
        return PageRequest.of(page, size, sort);
    }

    private void requirePositivePageNumber(int pageNumber) {
        if (pageNumber < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page number must be positive");
        }
    }
}
