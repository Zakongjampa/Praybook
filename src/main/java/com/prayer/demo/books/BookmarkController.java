package com.prayer.demo.books;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/users/me/bookmarks")
@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@Tag(name = "Bookmarks", description = "Manage page bookmarks for the currently authenticated user.")
@SecurityRequirement(name = "bearerAuth")
public class BookmarkController {
    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    @GetMapping
    @Operation(summary = "List my bookmarks", description = "Paginated; only bookmarks for currently published books are returned.")
    public Page<BookmarkedPageDTO> getBookmarks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        return bookmarkService.getBookmarks(authentication.getName(), pageable(page, size));
    }

    @PostMapping("/{bookId}/pages/{pageNumber}")
    @Operation(summary = "Bookmark a page", description = "Uses the authenticated account; no user ID is accepted.")
    public ResponseEntity<Void> createBookmark(
            @PathVariable Long bookId,
            @PathVariable int pageNumber,
            Authentication authentication) {
        if (pageNumber < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page number must be positive");
        }
        boolean created = bookmarkService.createBookmark(authentication.getName(), bookId, pageNumber);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }

    @DeleteMapping("/{bookId}/pages/{pageNumber}")
    @Operation(summary = "Remove my bookmark", description =
            "Inputs: bookId and pageNumber. Output: 204 No Content; only the authenticated user's bookmark is removed.")
    public ResponseEntity<Void> deleteBookmark(
            @PathVariable Long bookId,
            @PathVariable int pageNumber,
            Authentication authentication) {
        if (pageNumber < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page number must be positive");
        }
        bookmarkService.deleteBookmark(authentication.getName(), bookId, pageNumber);
        return ResponseEntity.noContent().build();
    }

    private Pageable pageable(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by("createdAt").descending());
    }
}
