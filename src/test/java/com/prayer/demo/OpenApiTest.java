package com.prayer.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class OpenApiTest extends AbstractIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void publishesApiDocumentWithoutAuthentication() throws Exception {
        String document = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Prayer Book API"))
                .andExpect(jsonPath("$.paths['/api/v1/tsoks'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tsoks/{shareToken}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/signup'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users'].post").doesNotExist())
                .andExpect(jsonPath("$.paths['/signup']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/admin/users/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/users/{id}'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/books'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/prayer'].get").exists())
                .andExpect(jsonPath("$.paths['/prayer']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/prayer'].get.description").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/users/me/likes'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me/favorites'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me/favorites/{bookId}'].post").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.schemas.AuthResponseDTO.properties.role.type").value("string"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode paths = objectMapper.readTree(document).path("paths");
        paths.properties().forEach(path -> path.getValue().properties().forEach(operation -> {
            org.junit.jupiter.api.Assertions.assertTrue(
                    operation.getValue().hasNonNull("summary"),
                    path.getKey() + " " + operation.getKey() + " should have a summary");
            org.junit.jupiter.api.Assertions.assertTrue(
                    operation.getValue().hasNonNull("description"),
                    path.getKey() + " " + operation.getKey() + " should have an input/output description");
        }));
    }

    @Test
    void servesSwaggerUiWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
