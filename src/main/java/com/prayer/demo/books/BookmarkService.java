package com.prayer.demo.books;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;

@Service
public class BookmarkService {
    private final BookmarkRepo bookmarkRepo;
    private final BookRepo bookRepo;
    private final BookPageRepo pageRepo;
    private final UserRepo userRepo;

    public BookmarkService(BookmarkRepo bookmarkRepo, BookRepo bookRepo, BookPageRepo pageRepo, UserRepo userRepo) {
        this.bookmarkRepo = bookmarkRepo;
        this.bookRepo = bookRepo;
        this.pageRepo = pageRepo;
        this.userRepo = userRepo;
    }

    @Transactional(readOnly = true)
    public Page<BookmarkedPageDTO> getBookmarks(String username, Pageable pageable) {
        User user = findUser(username);
        return bookmarkRepo.findVisibleForUser(user.getId(), BookPublicationStatus.PUBLISHED, pageable)
                .map(bookmark -> new BookmarkedPageDTO(
                        bookmark.getBookPage().getBook().getId(),
                        bookmark.getBookPage().getBook().getTitle(),
                        bookmark.getBookPage().getPageNumber(),
                        bookmark.getCreatedAt()));
    }

    @Transactional
    public boolean createBookmark(String username, Long bookId, int pageNumber) {
        User user = findUser(username);
        bookRepo.findByIdAndStatus(bookId, BookPublicationStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        BookPage page = pageRepo.findByBookIdAndPageNumber(bookId, pageNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book page not found"));
        if (bookmarkRepo.findByUserIdAndBookPageId(user.getId(), page.getId()).isPresent()) {
            return false;
        }
        Bookmark bookmark = new Bookmark();
        bookmark.setUser(user);
        bookmark.setBookPage(page);
        bookmarkRepo.save(bookmark);
        return true;
    }

    @Transactional
    public void deleteBookmark(String username, Long bookId, int pageNumber) {
        User user = findUser(username);
        BookPage page = pageRepo.findByBookIdAndPageNumber(bookId, pageNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book page not found"));
        Bookmark bookmark = bookmarkRepo.findByUserIdAndBookPageId(user.getId(), page.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bookmark not found"));
        bookmarkRepo.delete(bookmark);
    }

    private User findUser(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }
}
