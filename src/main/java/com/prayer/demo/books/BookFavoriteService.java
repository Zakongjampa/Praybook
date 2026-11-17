package com.prayer.demo.books;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;

@Service
public class BookFavoriteService {
    private final BookFavoriteRepo favoriteRepo;
    private final BookRepo bookRepo;
    private final UserRepo userRepo;

    public BookFavoriteService(BookFavoriteRepo favoriteRepo, BookRepo bookRepo, UserRepo userRepo) {
        this.favoriteRepo = favoriteRepo;
        this.bookRepo = bookRepo;
        this.userRepo = userRepo;
    }

    @Transactional
    public boolean favoriteBook(String username, Long bookId) {
        User user = findUser(username);
        Book book = bookRepo.findByIdAndStatus(bookId, BookPublicationStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        if (favoriteRepo.existsByUserIdAndBookId(user.getId(), bookId)) {
            return false;
        }

        BookFavorite favorite = new BookFavorite();
        favorite.setUser(user);
        favorite.setBook(book);
        favoriteRepo.save(favorite);
        return true;
    }

    @Transactional
    public void removeFavorite(String username, Long bookId) {
        User user = findUser(username);
        BookFavorite favorite = favoriteRepo.findByUserIdAndBookId(user.getId(), bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book favorite not found"));
        favoriteRepo.delete(favorite);
    }

    @Transactional(readOnly = true)
    public List<Long> getFavoriteBookIds(String username) {
        User user = findUser(username);
        return favoriteRepo.findVisibleBookIdsByUserId(user.getId(), BookPublicationStatus.PUBLISHED);
    }

    @Transactional(readOnly = true)
    public List<BookDTO> getFavoriteBooks(String username) {
        User user = findUser(username);
        return favoriteRepo.findVisibleByUserId(user.getId(), BookPublicationStatus.PUBLISHED)
                .stream()
                .map(BookFavorite::getBook)
                .map(BookMapper::toDTO)
                .toList();
    }

    private User findUser(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }
}
