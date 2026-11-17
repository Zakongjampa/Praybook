package com.prayer.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.prayer.demo.prayers.Prayer;
import com.prayer.demo.prayers.PrayerRepo;
import com.prayer.demo.books.Book;
import com.prayer.demo.books.BookFavorite;
import com.prayer.demo.books.BookFavoriteRepo;
import com.prayer.demo.books.BookPage;
import com.prayer.demo.books.BookPageRepo;
import com.prayer.demo.books.BookRepo;
import com.prayer.demo.books.Bookmark;
import com.prayer.demo.books.BookmarkRepo;
import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;
import org.springframework.dao.DataIntegrityViolationException;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywayMigrationTest extends AbstractIntegrationTest {
    @Autowired
    private Flyway flyway;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PrayerRepo prayerRepo;

    @Autowired
    private BookRepo bookRepo;

    @Autowired
    private BookPageRepo bookPageRepo;

    @Autowired
    private BookmarkRepo bookmarkRepo;

    @Autowired
    private BookFavoriteRepo bookFavoriteRepo;

    @Test
    void appliesBaselineMigrationAndCreatesSchemaMatchingEntities() {
        assertEquals(3, flyway.info().applied().length);
    }

    @Test
    @Transactional
    void migratedSchemaSupportsGeneratedUserAndPrayerIds() {
        User user = new User();
        user.setUsername("flyway-test-user");
        user.setFirstName("Flyway");
        user.setLastName("Test");
        user.setHashedPassword("not-a-real-password");
        assertNotNull(userRepo.saveAndFlush(user).getId());

        Prayer prayer = new Prayer();
        prayer.setName("Flyway test prayer");
        prayer.setContent("Test content");
        assertTrue(prayerRepo.saveAndFlush(prayer).getNumber() > 0);
    }

    @Test
    @Transactional
    void migratedSchemaEnforcesUniquePageNumbersPerBook() {
        Book book = new Book();
        book.setTitle("Flyway test book");
        book = bookRepo.saveAndFlush(book);

        BookPage page = new BookPage();
        page.setBook(book);
        page.setPageNumber(1);
        page.setContent("First page");
        bookPageRepo.saveAndFlush(page);

        BookPage duplicate = new BookPage();
        duplicate.setBook(book);
        duplicate.setPageNumber(1);
        duplicate.setContent("Duplicate page");
        assertThrows(DataIntegrityViolationException.class, () -> bookPageRepo.saveAndFlush(duplicate));
    }

    @Test
    @Transactional
    void migratedSchemaEnforcesPositivePageNumbers() {
        Book book = new Book();
        book.setTitle("Page constraint test book");
        book = bookRepo.saveAndFlush(book);

        BookPage invalidPage = new BookPage();
        invalidPage.setBook(book);
        invalidPage.setPageNumber(0);
        invalidPage.setContent("Invalid page");
        assertThrows(DataIntegrityViolationException.class, () -> bookPageRepo.saveAndFlush(invalidPage));
    }

    @Test
    @Transactional
    void migratedSchemaEnforcesUniqueUserAndPageBookmarks() {
        Book book = new Book();
        book.setTitle("Bookmark constraint test book");
        book = bookRepo.saveAndFlush(book);

        BookPage page = new BookPage();
        page.setBook(book);
        page.setPageNumber(1);
        page.setContent("Bookmarkable page");
        page = bookPageRepo.saveAndFlush(page);

        User user = new User();
        user.setUsername("flyway-bookmark-test-user");
        user = userRepo.saveAndFlush(user);

        Bookmark bookmark = new Bookmark();
        bookmark.setUser(user);
        bookmark.setBookPage(page);
        bookmarkRepo.saveAndFlush(bookmark);

        Bookmark duplicate = new Bookmark();
        duplicate.setUser(user);
        duplicate.setBookPage(page);
        assertThrows(DataIntegrityViolationException.class, () -> bookmarkRepo.saveAndFlush(duplicate));
    }

    @Test
    @Transactional
    void migratedSchemaEnforcesUniqueUserAndBookFavorites() {
        Book book = new Book();
        book.setTitle("Favorite constraint test book");
        book = bookRepo.saveAndFlush(book);

        User user = new User();
        user.setUsername("flyway-book-favorite-test-user");
        user = userRepo.saveAndFlush(user);

        BookFavorite favorite = new BookFavorite();
        favorite.setUser(user);
        favorite.setBook(book);
        bookFavoriteRepo.saveAndFlush(favorite);

        BookFavorite duplicate = new BookFavorite();
        duplicate.setUser(user);
        duplicate.setBook(book);
        assertThrows(DataIntegrityViolationException.class, () -> bookFavoriteRepo.saveAndFlush(duplicate));
    }
}
