package com.terrum.projects.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminProjectMediaControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldUploadValidCoverAndPdfPlan() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        MockMultipartFile cover = new MockMultipartFile("file", "cover.jpg", "image/jpeg", "fake-image".getBytes());
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(cover)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("COVER"))
                .andExpect(jsonPath("$.url").exists());

        MockMultipartFile plan = new MockMultipartFile("file", "plano.pdf", "application/pdf", "%PDF-test".getBytes());
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/plan", projectId)
                        .file(plan)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("PLAN"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.fileKind").value("PDF"));

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cover.type").value("COVER"))
                .andExpect(jsonPath("$.plan.type").value("PLAN"));
    }

    @Test
    void shouldRejectInvalidUploadType() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);
        MockMultipartFile executable = new MockMultipartFile("file", "malware.exe", "application/x-msdownload", "bad".getBytes());

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(executable)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectEmptyUpload() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);
        MockMultipartFile empty = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(empty)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReplaceCoverKeepingOnlyLatestActiveCover() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        MockMultipartFile firstCover = new MockMultipartFile("file", "cover-1.jpg", "image/jpeg", "first-image".getBytes());
        String firstResponse = mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(firstCover)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        MockMultipartFile secondCover = new MockMultipartFile("file", "cover-2.webp", "image/webp", "second-image".getBytes());
        String secondResponse = mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(secondCover)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalFilename").value("cover-2.webp"))
                .andReturn().getResponse().getContentAsString();

        long firstId = objectMapper.readTree(firstResponse).get("id").asLong();
        long secondId = objectMapper.readTree(secondResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cover.id").value(secondId))
                .andExpect(jsonPath("$.cover.id").value(org.hamcrest.Matchers.not(firstId)));
    }

    @Test
    void shouldUploadMultipleGalleryImagesOrdered() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(new MockMultipartFile("file", "gallery-1.png", "image/png", "image-one".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sortOrder").value(0));

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(new MockMultipartFile("file", "gallery-2.webp", "image/webp", "image-two".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sortOrder").value(1));

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gallery.size()").value(2))
                .andExpect(jsonPath("$.gallery[0].sortOrder").value(0))
                .andExpect(jsonPath("$.gallery[1].sortOrder").value(1));
    }

    @Test
    void shouldProtectAdminMediaEndpoints() throws Exception {
        MockMultipartFile cover = new MockMultipartFile("file", "cover.jpg", "image/jpeg", "fake-image".getBytes());
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", 1L).file(cover))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldDeleteGalleryImage() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);
        MockMultipartFile image = new MockMultipartFile("file", "galeria.png", "image/png", "fake-image".getBytes());
        String response = mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(image)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long documentId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(delete("/api/v1/admin/projects/{projectId}/media/{documentId}", projectId, documentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gallery.size()").value(0));
    }

    @Test
    void shouldNotExposeUnpublishedProjectMediaPublicly() throws Exception {
        String token = loginAndGetToken();
        String created = mockMvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectPayload("Media Oculto Terrum", "MOT-01", false)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode project = objectMapper.readTree(created);
        long projectId = project.get("id").asLong();
        String slug = project.get("slug").asText();

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(new MockMultipartFile("file", "cover.jpg", "image/jpeg", "fake-image".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/public/projects/{slug}/media", slug))
                .andExpect(status().isNotFound());
    }

    private long createProject(String token) throws Exception {
        String response = mockMvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectPayload("Media Terrum Test", "MT-01", true)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String projectPayload(String name, String lotCode, boolean published) {
        return """
                {
                  "name": "%s",
                  "location": "Armenia, Quindio",
                  "description": "Proyecto para validar multimedia.",
                  "status": "ACTIVE",
                  "startingPrice": 88000000,
                  "areaRange": "1000 m2 - 1800 m2",
                  "published": %s,
                  "lots": [{"code":"%s","areaSquareMeters":1100,"price":88000000,"status":"AVAILABLE","topography":"plana"}]
                }
                """.formatted(name, published, lotCode);
    }

    private String loginAndGetToken() throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .with(request -> { request.setRemoteAddr("10.20.0.1"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"superadmin@terrum.local","password":"SuperAdmin123*"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.get("accessToken").asText();
    }
}
