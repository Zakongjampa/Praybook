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

    private Prayer createPrayer(String label) {
        Prayer prayer = new Prayer();
        prayer.setName(label + "-" + UUID.randomUUID());
        prayer.setContent("Prayer text");
        return prayerRepo.save(prayer);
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

    private String tokenFromUrl(String url) {
        return url.substring(url.lastIndexOf('/') + 1);
    }
}
