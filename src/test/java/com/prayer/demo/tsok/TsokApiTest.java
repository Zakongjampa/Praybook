package com.prayer.demo.tsok;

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
import com.prayer.demo.books.Book;
import com.prayer.demo.books.BookPublicationStatus;
import com.prayer.demo.books.BookRepo;
import com.prayer.demo.prayers.Prayer;
import com.prayer.demo.prayers.PrayerRepo;
import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
class TsokApiTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PrayerRepo prayerRepo;

    @Autowired
    private TsokRepo tsokRepo;

    @Autowired
    private BookRepo bookRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @Transactional
    void authenticatedUserCreatesTsokThatGuestsCanReadLikeAndResume() throws Exception {
        Prayer first = createPrayer("first");
        Prayer second = createPrayer("second");
        String accessToken = createAccessToken();

        MvcResult createResult = mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Shared prayer", first.getNumber(), second.getNumber())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRAYER"))
                .andExpect(jsonPath("$.prayers[0].prayer.name").value(first.getName()))
                .andExpect(jsonPath("$.prayers[1].prayer.name").value(second.getName()))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String shareToken = tokenFromUrl(created.get("shareUrl").asText());
        String manageToken = created.get("manageToken").asText();

        mockMvc.perform(get("/api/v1/tsoks/" + shareToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prayers[0].position").value(0))
                .andExpect(jsonPath("$.prayers[1].position").value(1))
                .andExpect(jsonPath("$.books").isEmpty())
                .andExpect(jsonPath("$.manageToken").doesNotExist());

        MvcResult participantResult = mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/participants"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(0))
                .andReturn();
        String participantToken = objectMapper.readTree(participantResult.getResponse().getContentAsString())
                .get("participantToken").asText();

        mockMvc.perform(put("/api/v1/tsoks/" + shareToken + "/progress")
                        .header("X-Tsok-Participant-Token", participantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(1));

        mockMvc.perform(get("/api/v1/tsoks/" + shareToken + "/progress")
                        .header("X-Tsok-Participant-Token", participantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(1));

        mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/likes/" + first.getNumber())
                        .header("X-Tsok-Participant-Token", participantToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/likes/" + first.getNumber())
                        .header("X-Tsok-Participant-Token", participantToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tsoks/" + shareToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Changed", second.getNumber(), first.getNumber())))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/tsoks/" + shareToken)
                        .header("X-Tsok-Manage-Token", manageToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Changed", second.getNumber(), first.getNumber())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Changed"))
                .andExpect(jsonPath("$.prayers[0].prayer.name").value(second.getName()));
    }

    @Test
    @Transactional
    void ownerCanListExistingTsoksWithoutBreakingOriginalLinks() throws Exception {
        Prayer prayer = createPrayer("owner-list");
        String accessToken = createAccessToken();
        MvcResult createdResult = mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("My Tsok", prayer.getNumber())))
                .andExpect(status().isCreated())
                .andReturn();
        String originalToken = tokenFromUrl(objectMapper.readTree(
                createdResult.getResponse().getContentAsString()).get("shareUrl").asText());

        mockMvc.perform(get("/api/v1/tsoks/mine"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/tsoks/mine")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("My Tsok"))
                .andExpect(jsonPath("$[0].type").value("PRAYER"))
                .andExpect(jsonPath("$[0].entryCount").value(1))
                .andExpect(jsonPath("$[0].shareToken").value(originalToken));

        Tsok legacyTsok = tsokRepo.findByOwnerShareToken(originalToken).orElseThrow();
        legacyTsok.setOwnerShareToken(null);
        tsokRepo.saveAndFlush(legacyTsok);
        MvcResult listResult = mockMvc.perform(get("/api/v1/tsoks/mine")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andReturn();
        String restoredToken = objectMapper.readTree(listResult.getResponse().getContentAsString())
                .get(0).get("shareToken").asText();
        org.junit.jupiter.api.Assertions.assertNotEquals(originalToken, restoredToken);

        mockMvc.perform(get("/api/v1/tsoks/" + originalToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tsoks/" + restoredToken))
                .andExpect(status().isOk());
        MvcResult participantResult = mockMvc.perform(post("/api/v1/tsoks/" + restoredToken + "/participants"))
                .andExpect(status().isCreated())
                .andReturn();
        String participantToken = objectMapper.readTree(participantResult.getResponse().getContentAsString())
                .get("participantToken").asText();
        mockMvc.perform(get("/api/v1/tsoks/" + restoredToken + "/progress")
                        .header("X-Tsok-Participant-Token", participantToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tsoks/mine")
                        .header("Authorization", "Bearer " + createAccessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void onlyOwnerCanDeleteTsokFromTheirList() throws Exception {
        Prayer prayer = createPrayer("owner-delete");
        String ownerToken = createAccessToken();
        String otherToken = createAccessToken();
        MvcResult createdResult = mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Delete my Tsok", prayer.getNumber())))
                .andExpect(status().isCreated())
                .andReturn();
        String shareToken = tokenFromUrl(objectMapper.readTree(
                createdResult.getResponse().getContentAsString()).get("shareUrl").asText());
        MvcResult participantResult = mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/participants"))
                .andExpect(status().isCreated())
                .andReturn();
        String participantToken = objectMapper.readTree(participantResult.getResponse().getContentAsString())
                .get("participantToken").asText();
        mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/likes/" + prayer.getNumber())
                        .header("X-Tsok-Participant-Token", participantToken))
                .andExpect(status().isCreated());
        MvcResult listResult = mockMvc.perform(get("/api/v1/tsoks/mine")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn();
        long id = objectMapper.readTree(listResult.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        mockMvc.perform(delete("/api/v1/tsoks/mine/" + id))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/tsoks/mine/" + id)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/tsoks/" + shareToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/tsoks/mine/" + id)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/tsoks/" + shareToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/tsoks/mine")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @Transactional
    void guestCannotCreateTsokAndAccountCannotCreateMoreThanThree() throws Exception {
        Prayer prayer = createPrayer("limit-test");
        mockMvc.perform(post("/api/v1/tsoks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Guest", prayer.getNumber())))
                .andExpect(status().isUnauthorized());

        String accessToken = createAccessToken();
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/tsoks")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestJson("Tsok " + i, prayer.getNumber())))
                    .andExpect(status().isCreated());
        }
        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Too many", prayer.getNumber())))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + createAccessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Another account", prayer.getNumber())))
                .andExpect(status().isCreated());
    }

    @Test
    @Transactional
    void guestCanDeleteTsokWithItsManagementToken() throws Exception {
        Prayer prayer = createPrayer("delete-test");
        MvcResult createResult = mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + createAccessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("Delete me", prayer.getNumber())))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String shareToken = tokenFromUrl(created.get("shareUrl").asText());
        String manageToken = created.get("manageToken").asText();

        mockMvc.perform(delete("/api/v1/tsoks/" + shareToken)
                        .header("X-Tsok-Manage-Token", manageToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/tsoks/" + shareToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void bookTsokKeepsPublishedBooksInOrderAndTracksGuestProgress() throws Exception {
        Book first = createBook("first", BookPublicationStatus.PUBLISHED);
        Book second = createBook("second", BookPublicationStatus.PUBLISHED);
        String accessToken = createAccessToken();

        MvcResult createResult = mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequestJson("Book collection", second.getId(), first.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("BOOK"))
                .andExpect(jsonPath("$.prayers").isEmpty())
                .andExpect(jsonPath("$.books[0].position").value(0))
                .andExpect(jsonPath("$.books[0].book.id").value(second.getId()))
                .andExpect(jsonPath("$.books[1].book.id").value(first.getId()))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String shareToken = tokenFromUrl(created.get("shareUrl").asText());
        String manageToken = created.get("manageToken").asText();

        mockMvc.perform(get("/api/v1/tsoks/" + shareToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("BOOK"))
                .andExpect(jsonPath("$.books[0].book.title").value(second.getTitle()))
                .andExpect(jsonPath("$.books[1].position").value(1))
                .andExpect(jsonPath("$.manageToken").doesNotExist());

        MvcResult participantResult = mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/participants"))
                .andExpect(status().isCreated())
                .andReturn();
        String participantToken = objectMapper.readTree(participantResult.getResponse().getContentAsString())
                .get("participantToken").asText();

        mockMvc.perform(put("/api/v1/tsoks/" + shareToken + "/progress")
                        .header("X-Tsok-Participant-Token", participantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(2));

        mockMvc.perform(put("/api/v1/tsoks/" + shareToken + "/progress")
                        .header("X-Tsok-Participant-Token", participantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":3}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/tsoks/" + shareToken + "/likes/1")
                        .header("X-Tsok-Participant-Token", participantToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/tsoks/" + shareToken)
                        .header("X-Tsok-Manage-Token", manageToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequestJson("Reordered books", first.getId(), second.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.books[0].book.id").value(first.getId()));
    }

    @Test
    @Transactional
    void rejectsMixedDuplicateMissingAndUnpublishedBookEntries() throws Exception {
        Book published = createBook("published", BookPublicationStatus.PUBLISHED);
        Book draft = createBook("draft", BookPublicationStatus.DRAFT);
        Prayer prayer = createPrayer("mixed-test");
        String accessToken = createAccessToken();

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mixed\",\"type\":\"BOOK\",\"bookIds\":[" + published.getId()
                                + "],\"prayerIds\":[" + prayer.getNumber() + "]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequestJson("Empty")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequestJson("Duplicate", published.getId(), published.getId())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequestJson("Draft", draft.getId())))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/tsoks")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookRequestJson("Unknown", Long.MAX_VALUE)))
                .andExpect(status().isNotFound());
    }

    private Prayer createPrayer(String label) {
        Prayer prayer = new Prayer();
        prayer.setName(label + "-" + UUID.randomUUID());
        prayer.setContent("Prayer text");
        return prayerRepo.save(prayer);
    }

    private Book createBook(String label, BookPublicationStatus status) {
        Book book = new Book();
        book.setTitle(label + "-" + UUID.randomUUID());
        book.setPublicationStatus(status);
        return bookRepo.saveAndFlush(book);
    }

    private String createAccessToken() throws Exception {
        String username = "tsok-" + UUID.randomUUID();
        String uniqueName = UUID.randomUUID().toString();
        User user = new User();
        user.setUsername(username);
        user.setFirstName("First-" + uniqueName);
        user.setLastName("Last-" + uniqueName);
        user.setHashedPassword(passwordEncoder.encode("test-password"));
        userRepo.save(user);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username
                                + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private String requestJson(String name, Long... prayerIds) {
        return "{\"name\":\"" + name + "\",\"prayerIds\":["
                + String.join(",", java.util.Arrays.stream(prayerIds).map(String::valueOf).toList())
                + "]}";
    }

    private String bookRequestJson(String name, Long... bookIds) {
        return "{\"name\":\"" + name + "\",\"type\":\"BOOK\",\"bookIds\":["
                + String.join(",", java.util.Arrays.stream(bookIds).map(String::valueOf).toList())
                + "]}";
    }

    private String tokenFromUrl(String url) {
        return url.substring(url.lastIndexOf('/') + 1);
    }
}
