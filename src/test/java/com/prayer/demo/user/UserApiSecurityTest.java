package com.prayer.demo.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prayer.demo.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.prayer.demo.prayers.Prayer;
import com.prayer.demo.prayers.PrayerRepo;

@AutoConfigureMockMvc
class UserApiSecurityTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepo userRepo;
    @Autowired
    private PrayerRepo prayerRepo;
    @Autowired
    private PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void registrationIsPublicButStillValidatesItsRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void signupIsPublicAndCreatesARegularUser() throws Exception {
        String username = "signup-" + UUID.randomUUID();
        String uniqueName = UUID.randomUUID().toString();

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username
                                + "\",\"firstName\":\"First-" + uniqueName
                                + "\",\"lastName\":\"Last-" + uniqueName + "\","
                                + "\"password\":\"valid-password\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.admin").doesNotExist());
    }

    @Test
    void accountDataRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listingUsersRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void privateLikeRoutesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/liked/top-liked"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/me/likes"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me/likes/prayers"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/users/me/likes/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/users/me/likes/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/users/me/likes/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/liked/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void authenticatedUserCanOnlyAccessLikesThroughCurrentUserRoutes() throws Exception {
        String username = "likes-" + UUID.randomUUID();
        String uniqueName = UUID.randomUUID().toString();
        User user = new User();
        user.setUsername(username);
        user.setFirstName("First-" + uniqueName);
        user.setLastName("Last-" + uniqueName);
        user.setHashedPassword(passwordEncoder.encode("test-password"));
        userRepo.save(user);

        Prayer prayer = new Prayer();
        prayer.setName("liked-prayer-" + UUID.randomUUID());
        prayer.setContent("Prayer text");
        Prayer savedPrayer = prayerRepo.save(prayer);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String accessToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(post("/api/v1/users/me/likes/" + savedPrayer.getNumber())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/users/me/likes")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(savedPrayer.getNumber()));

        mockMvc.perform(get("/api/v1/users/me/likes/prayers")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].number").value(savedPrayer.getNumber()));

        mockMvc.perform(get("/api/v1/liked/" + user.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/users/me/likes/" + savedPrayer.getNumber())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me/likes")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void refreshRejectsUnknownToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"unknown-token\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void prayerReadsArePublicButMutationsRequireAdmin() throws Exception {
        Prayer prayer = new Prayer();
        prayer.setName("public-prayer-" + UUID.randomUUID());
        prayer.setContent("Prayer text");
        Prayer savedPrayer = prayerRepo.save(prayer);

        String username = "prayer-security-" + UUID.randomUUID();
        String uniqueName = UUID.randomUUID().toString();
        User user = new User();
        user.setUsername(username);
        user.setFirstName("First-" + uniqueName);
        user.setLastName("Last-" + uniqueName);
        user.setHashedPassword(passwordEncoder.encode("test-password"));
        userRepo.save(user);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String accessToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(get("/api/v1/prayer"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/prayer/" + savedPrayer.getNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(savedPrayer.getName()));

        mockMvc.perform(get("/api/v1/prayer/" + Long.MAX_VALUE))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/prayer")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Prayer\",\"content\":\"Text\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/prayer/1")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Prayer\",\"content\":\"Updated text\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/prayer/1")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void administratorCanCreateUpdateAndDeletePrayers() throws Exception {
        String username = "admin-prayer-" + UUID.randomUUID();
        User admin = new User();
        admin.setUsername(username);
        admin.setFirstName("Admin");
        admin.setLastName("Test");
        admin.setHashedPassword(passwordEncoder.encode("test-password"));
        admin.setAdmin(true);
        userRepo.save(admin);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String accessToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        MvcResult createResult = mockMvc.perform(post("/api/v1/prayer")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Admin prayer\",\"content\":\"Prayer text\","
                                + "\"sourceBook\":\"Prayer Book\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceBook").value("Prayer Book"))
                .andReturn();
        long prayerId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("number").asLong();

        String oversizedName = "a".repeat(256);
        mockMvc.perform(post("/api/v1/prayer")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + oversizedName + "\",\"content\":\"Prayer text\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/prayer/" + prayerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceBook").value("Prayer Book"));

        mockMvc.perform(put("/api/v1/prayer/" + prayerId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated prayer\",\"content\":\"Updated text\","
                                + "\"sourceBook\":\"Updated Prayer Book\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated prayer"))
                .andExpect(jsonPath("$.sourceBook").value("Updated Prayer Book"));

        mockMvc.perform(delete("/api/v1/prayer/" + prayerId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @Transactional
    void loginRefreshesTokensAndAuthenticatesBearerRequests() throws Exception {
        String username = "jwt-test-" + UUID.randomUUID();
        User user = new User();
        user.setUsername(username);
        user.setEmail("me-" + UUID.randomUUID() + "@example.com");
        user.setFirstName("JWT");
        user.setLastName("Test");
        user.setHashedPassword(passwordEncoder.encode("test-password"));
        User savedUser = userRepo.save(user);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        JsonNode loginResponse = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginResponse.get("accessToken").asText();
        String refreshToken = loginResponse.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedUser.getId()))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.email").value(savedUser.getEmail()))
                .andExpect(jsonPath("$.firstName").value("JWT"))
                .andExpect(jsonPath("$.lastName").value("Test"));

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode refreshedResponse = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertNotEquals(
                refreshToken, refreshedResponse.get("refreshToken").asText());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized());
    }
}
