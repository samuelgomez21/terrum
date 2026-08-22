package com.terrum.projects.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldRejectAdminProjectCreationWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/admin/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProjectPayload()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAdminProjectUpdateWithoutToken() throws Exception {
        mockMvc.perform(put("/api/v1/admin/projects/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProjectPayload("Proyecto sin token", "ACTIVE")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldFindProjectsWithValidToken() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(uniqueProjectPayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .param("search", "Proyecto Paginado")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Proyecto Paginado Terrum"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldCreateProjectWithValidToken() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProjectPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Bosques de Terrum"))
                .andExpect(jsonPath("$.slug").value("bosques-de-terrum"))
                .andExpect(jsonPath("$.availableLots").value(2))
                .andExpect(jsonPath("$.lots[0].topography").value("plana"));
    }

    @Test
    void shouldRejectInvalidProjectPayload() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "location": "Armenia, Quindio",
                                  "description": "Proyecto sin datos suficientes",
                                  "status": "ACTIVE",
                                  "startingPrice": 0,
                                  "areaRange": "",
                                  "lots": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validacion fallida"));
    }

    @Test
    void shouldGetAndUpdateProjectStatusWithoutRegeneratingSlug() throws Exception {
        String token = loginAndGetToken();
        String response = mockMvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(uniqueProjectPayload()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        Long id = json.get("id").asLong();
        String slug = json.get("slug").asText();

        mockMvc.perform(get("/api/v1/admin/projects/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(put("/api/v1/admin/projects/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProjectPayload("Nombre Editado P1C", "SOLD_OUT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nombre Editado P1C"))
                .andExpect(jsonPath("$.status").value("SOLD_OUT"))
                .andExpect(jsonPath("$.slug").value(slug));

        mockMvc.perform(get("/api/v1/admin/projects/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLD_OUT"))
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void shouldRejectInvalidProjectStatusOnUpdate() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(put("/api/v1/admin/projects/{id}", 1)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProjectPayload("Estado Invalido", "ARCHIVED")))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void shouldRejectAdminProjectPageAboveOneThousandWithoutClamping() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(get("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "1000")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1000));

        mockMvc.perform(get("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "1001")
                        .param("size", "10"))
                .andExpect(status().isBadRequest());
    }

    private String loginAndGetToken() throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .with(request -> { request.setRemoteAddr("10.20.0.3"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "superadmin@terrum.local",
                                  "password": "SuperAdmin123*"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        return json.get("accessToken").asText();
    }

    private String validProjectPayload() {
        return """
                {
                  "name": "Bosques de Terrum",
                  "location": "Armenia, Quindio",
                  "description": "Proyecto campestre para validar el flujo administrativo completo.",
                  "status": "ACTIVE",
                  "startingPrice": 88000000,
                  "areaRange": "1000 m2 - 1800 m2",
                  "lots": [
                    {
                      "code": "BT-01",
                      "areaSquareMeters": 1100,
                      "price": 88000000,
                      "status": "AVAILABLE",
                      "topography": "plana",
                      "commercialNote": "Cerca a zona social"
                    },
                    {
                      "code": "BT-02",
                      "areaSquareMeters": 1250,
                      "price": 92000000,
                      "status": "AVAILABLE",
                      "topography": "ondulada"
                    }
                  ]
                }
                """;
    }

    private String uniqueProjectPayload() {
        return """
                {
                  "name": "Proyecto Paginado Terrum",
                  "location": "Pereira, Risaralda",
                  "description": "Proyecto creado para validar consulta administrativa paginada.",
                  "status": "ACTIVE",
                  "startingPrice": 99000000,
                  "areaRange": "900 m2 - 1400 m2",
                  "lots": [
                    {
                      "code": "PPT-01",
                      "areaSquareMeters": 950,
                      "price": 99000000,
                      "status": "AVAILABLE"
                    }
                  ]
                }
                """;
    }

    private String updateProjectPayload(String name, String status) {
        return """
                {
                  "name": "%s",
                  "location": "Pereira, Risaralda",
                  "description": "Proyecto editado desde admin.",
                  "shortDescription": "Resumen editado.",
                  "status": "%s",
                  "startingPrice": 99000000,
                  "areaRange": "900 m2 - 1400 m2",
                  "featured": true,
                  "published": true,
                  "sortOrder": 2,
                  "mainImageUrl": "https://example.com/editado.jpg",
                  "metaTitle": "Editado P1D",
                  "metaDescription": "Meta editada P1D"
                }
                """.formatted(name, status);
    }
}
