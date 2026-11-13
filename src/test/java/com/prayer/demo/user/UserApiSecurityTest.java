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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.prayer.demo.prayers.Prayer;
import com.prayer.demo.prayers.PrayerRepo;

@SpringBootTest(properties = "app.jwt.secret=dGVzdC1qd3QtaG1hYy1zaGEyNTYta2V5LW11c3QtYmUtMzItYnl0ZXM=")
@AutoConfigureMockMvc
class UserApiSecurityTest {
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
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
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
    }

    @Test
    void listingUsersRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized());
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

        mockMvc.perform(get("/prayer"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/prayer/" + savedPrayer.getNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(savedPrayer.getName()));

        mockMvc.perform(get("/prayer/" + Long.MAX_VALUE))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/prayer")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Prayer\",\"content\":\"Text\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/prayer/1")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Prayer\",\"content\":\"Updated text\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/prayer/1")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void loginRefreshesTokensAndAuthenticatesBearerRequests() throws Exception {
        String username = "jwt-test-" + UUID.randomUUID();
        User user = new User();
        user.setUsername(username);
        user.setFirstName("JWT");
        user.setLastName("Test");
        user.setHashedPassword(passwordEncoder.encode("test-password"));
        userRepo.save(user);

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
                .andExpect(jsonPath("$.username").value(username));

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
