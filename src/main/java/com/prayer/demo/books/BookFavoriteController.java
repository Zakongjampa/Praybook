package com.prayer.demo.books;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/users/me/favorites")
@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@Tag(name = "Book favorites", description = "Manage favorite books for the currently authenticated user.")
@SecurityRequirement(name = "bearerAuth")
public class BookFavoriteController {
    private final BookFavoriteService favoriteService;

    public BookFavoriteController(BookFavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @PostMapping("/{bookId}")
    @Operation(summary = "Favorite a book", description =
            "Input: published bookId in the path; no body. Output: 201 for a new favorite, 200 if already favorited.")
    public ResponseEntity<Void> favoriteBook(
            @PathVariable Long bookId,
            Authentication authentication) {
        boolean created = favoriteService.favoriteBook(authentication.getName(), bookId);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }

    @PutMapping("/{bookId}")
    @Operation(summary = "Ensure a book is favorited", description =
            "Input: published bookId in the path; no body. Output: 204 No Content; safe to repeat.")
    public ResponseEntity<Void> putFavoriteBook(
            @PathVariable Long bookId,
            Authentication authentication) {
        favoriteService.favoriteBook(authentication.getName(), bookId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{bookId}")
    @Operation(summary = "Remove a book favorite", description =
            "Input: bookId in the path; no body. Output: 204 No Content.")
    public ResponseEntity<Void> removeFavorite(
            @PathVariable Long bookId,
            Authentication authentication) {
        favoriteService.removeFavorite(authentication.getName(), bookId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/ids")
    @Operation(summary = "List my favorite book IDs", description =
            "Input: no body. Output: published book IDs in most-recently-favorited order.")
    public ResponseEntity<List<Long>> getFavoriteBookIds(Authentication authentication) {
        return ResponseEntity.ok(favoriteService.getFavoriteBookIds(authentication.getName()));
    }

    @GetMapping
    @Operation(summary = "List my favorite books", description =
            "Input: no body. Output: published book details in most-recently-favorited order.")
    public ResponseEntity<List<BookDTO>> getFavoriteBooks(Authentication authentication) {
        return ResponseEntity.ok(favoriteService.getFavoriteBooks(authentication.getName()));
    }
}
