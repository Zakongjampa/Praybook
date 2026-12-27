package com.prayer.demo.books;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prayer.demo.AbstractIntegrationTest;
import com.prayer.demo.auth.JwtTokenService;
import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
class BookApiTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepo bookRepo;

    @Autowired
    private BookPageRepo pageRepo;

    @Autowired
    private BookFavoriteRepo favoriteRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @Transactional
    void publicReadingShowsPublishedBooksAndNeighboringPagesOnly() throws Exception {
        Book published = createBook("Published", BookPublicationStatus.PUBLISHED);
        createPage(published, 4, "Page four");
        createPage(published, 1, "Page one");
        Book draft = createBook("Draft", BookPublicationStatus.DRAFT);
        createPage(draft, 1, "Secret draft page");

        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.content[0].title").value(published.getTitle()));
        mockMvc.perform(get("/api/v1/books/" + draft.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/books/" + draft.getId() + "/pages/1"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/books/" + published.getId() + "/pages/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Page one"))
                .andExpect(jsonPath("$.previousPageNumber").doesNotExist())
                .andExpect(jsonPath("$.nextPageNumber").value(4));
        mockMvc.perform(get("/api/v1/books/" + published.getId() + "/pages/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousPageNumber").value(1))
                .andExpect(jsonPath("$.nextPageNumber").doesNotExist());
        mockMvc.perform(get("/api/v1/books/" + published.getId() + "/pages/2"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/books/" + published.getId() + "/pages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].pageNumber").value(1))
                .andExpect(jsonPath("$.content[1].pageNumber").value(4));
    }

    @Test
    @Transactional
    void bookmarksAreScopedToAuthenticatedUser() throws Exception {
        Book book = createBook("Bookmarks", BookPublicationStatus.PUBLISHED);
        createPage(book, 3, "Page three");
        String firstUserToken = createAccessToken(false);
        String secondUserToken = createAccessToken(false);
        String bookmarkPath = "/api/v1/users/me/bookmarks/" + book.getId() + "/pages/3";

        mockMvc.perform(post(bookmarkPath).header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isCreated());
        mockMvc.perform(post(bookmarkPath).header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/me/bookmarks").header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].pageNumber").value(3));
        mockMvc.perform(get("/api/v1/users/me/bookmarks"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me/bookmarks").header("Authorization", "Bearer " + secondUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
        mockMvc.perform(delete(bookmarkPath).header("Authorization", "Bearer " + secondUserToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(bookmarkPath).header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @Transactional
    void bookFavoritesAreScopedToAuthenticatedUserAndReturnPublishedBooks() throws Exception {
        Book published = createBook("Favorite book", BookPublicationStatus.PUBLISHED);
        Book anotherPublished = createBook("Another favorite", BookPublicationStatus.PUBLISHED);
        Book draft = createBook("Draft book", BookPublicationStatus.DRAFT);
        String firstUserToken = createAccessToken(false);
        String secondUserToken = createAccessToken(false);
        String favoritesPath = "/api/v1/users/me/favorites";

        mockMvc.perform(get(favoritesPath))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(favoritesPath + "/" + published.getId())
                        .header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isCreated());
        mockMvc.perform(post(favoritesPath + "/" + published.getId())
                        .header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isOk());
        mockMvc.perform(put(favoritesPath + "/" + anotherPublished.getId())
                        .header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(post(favoritesPath + "/" + draft.getId())
                        .header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(favoritesPath).header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + published.getId() + ")].title").value("Favorite book"))
                .andExpect(jsonPath("$[?(@.id == " + anotherPublished.getId() + ")].title")
                        .value("Another favorite"));
        mockMvc.perform(get(favoritesPath + "/ids").header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@ == " + published.getId() + ")]").exists())
                .andExpect(jsonPath("$[?(@ == " + anotherPublished.getId() + ")]").exists());
        mockMvc.perform(get(favoritesPath).header("Authorization", "Bearer " + secondUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(delete(favoritesPath + "/" + published.getId())
                        .header("Authorization", "Bearer " + secondUserToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(favoritesPath + "/" + published.getId())
                        .header("Authorization", "Bearer " + firstUserToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @Transactional
    void bookManagementRequiresAdminAndAllowsPublication() throws Exception {
        String userToken = createAccessToken(false);
        String adminToken = createAccessToken(true);
        String bookRequest = "{\"title\":\"Created book\",\"author\":\"Author\","
                + "\"source\":\"Public domain source\",\"license\":\"Public domain\","
                + "\"publicationStatus\":\"PUBLISHED\"}";

        mockMvc.perform(post("/api/v1/admin/books")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequest))
                .andExpect(status().isForbidden());

        MvcResult result = mockMvc.perform(post("/api/v1/admin/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicationStatus").value("PUBLISHED"))
                .andReturn();
        JsonNode bookJson = objectMapper.readTree(result.getResponse().getContentAsString());
        long bookId = bookJson.get("id").asLong();

        mockMvc.perform(post("/api/v1/admin/books/" + bookId + "/pages")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNumber\":1,\"content\":\"A Markdown paragraph.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pageNumber").value(1));
        mockMvc.perform(get("/api/v1/books/" + bookId))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void bookUsedInTsokCannotBeUnpublishedOrDeleted() throws Exception {
        Book book = createBook("Shared book", BookPublicationStatus.PUBLISHED);
        String ownerToken = createAccessToken(false);
        String adminToken = createAccessToken(true);

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Shared books\",\"type\":\"BOOK\",\"bookIds\":["
                                + book.getId() + "]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/admin/books/" + book.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shared book\",\"publicationStatus\":\"DRAFT\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/admin/books/" + book.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/books/" + book.getId()))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void pageContentCannotExceedMysqlTextByteLimit() throws Exception {
        Book book = createBook("Content limit", BookPublicationStatus.DRAFT);
        String adminToken = createAccessToken(true);
        String content = "🙏".repeat(16_384);

        mockMvc.perform(post("/api/v1/admin/books/" + book.getId() + "/pages")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BookPageRequestDTO(1, content))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void invalidRequestsIncludeDetailsForMissingRequiredFields() throws Exception {
        String adminToken = createAccessToken(true);

        mockMvc.perform(post("/api/v1/admin/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Author\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/books"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("title"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be blank"));

        Book book = createBook("Missing page content", BookPublicationStatus.DRAFT);
        mockMvc.perform(post("/api/v1/admin/books/" + book.getId() + "/pages")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNumber\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("content"));
    }

    private Book createBook(String title, BookPublicationStatus status) {
        Book book = new Book();
        book.setTitle(title);
        book.setPublicationStatus(status);
        return bookRepo.saveAndFlush(book);
    }

    private void createPage(Book book, int pageNumber, String content) {
        BookPage page = new BookPage();
        page.setBook(book);
        page.setPageNumber(pageNumber);
        page.setContent(content);
        pageRepo.saveAndFlush(page);
    }

    private String createAccessToken(boolean admin) {
        String suffix = UUID.randomUUID().toString();
        User user = new User();
        user.setUsername("book-user-" + suffix);
        user.setFirstName("First");
        user.setLastName("Last");
        user.setHashedPassword(passwordEncoder.encode("test-password"));
        user.setAdmin(admin);
        userRepo.saveAndFlush(user);
        return jwtTokenService.createAccessToken(user);
    }
}
