package com.terrum.projects.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.auth.security.JwtService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.terrum.projects.repository.ProjectDocumentRepository;
import com.terrum.storage.StorageService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminProjectMediaControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @SpyBean
    private StorageService storageService;

    @Autowired
    private ProjectDocumentRepository projectDocumentRepository;

    @Test
    void shouldUploadValidCoverAndPdfPlan() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile cover = new MockMultipartFile("file", "cover.jpg", "image/jpeg", validJpeg);
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(cover)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("COVER"))
                .andExpect(jsonPath("$.url").exists());

        byte[] validPdf = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x34, 0x0A, 0x00, 0x00, 0x00};
        MockMultipartFile plan = new MockMultipartFile("file", "plano.pdf", "application/pdf", validPdf);
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/plan", projectId)
                        .file(plan)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("PLAN"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.fileKind").value("PDF"));

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cover.type").value("COVER"))
                .andExpect(jsonPath("$.plan.type").value("PLAN"));
    }

    @Test
    void shouldRejectInvalidUploadType_MagicBytesSpoofed() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        long initialCount = projectDocumentRepository.count();

        // Extension is .jpg, MIME is image/jpeg, but content is executable/garbage
        MockMultipartFile executable = new MockMultipartFile("file", "foto.jpg", "image/jpeg", "bad-executable-bytes".getBytes());

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(executable)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isBadRequest());

        assertThat(projectDocumentRepository.count()).isEqualTo(initialCount);
        verify(storageService, never()).storeProjectFile(any(), any(), any(), any());
    }

    @Test
    void shouldRejectMimeMismatch() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        // Valid PNG bytes, but declared as image/jpeg
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile mismatch = new MockMultipartFile("file", "image.jpg", "image/jpeg", pngBytes);

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(mismatch)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectEmptyUpload() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);
        MockMultipartFile empty = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(empty)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReplaceCoverKeepingOnlyLatestActiveCover() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile firstCover = new MockMultipartFile("file", "cover-1.jpg", "image/jpeg", validJpeg);
        String firstResponse = mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(firstCover)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        byte[] validWebp = new byte[]{0x52, 0x49, 0x46, 0x46, 0x00, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50, 0x00};
        MockMultipartFile secondCover = new MockMultipartFile("file", "cover-2.webp", "image/webp", validWebp);
        String secondResponse = mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(secondCover)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalFilename").value("cover-2.webp"))
                .andReturn().getResponse().getContentAsString();

        long firstId = objectMapper.readTree(firstResponse).get("id").asLong();
        long secondId = objectMapper.readTree(secondResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cover.id").value(secondId))
                .andExpect(jsonPath("$.cover.id").value(org.hamcrest.Matchers.not(firstId)));
    }

    @Test
    void shouldUploadMultipleGalleryImagesOrdered() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);

        byte[] validPng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x00};
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(new MockMultipartFile("file", "gallery-1.png", "image/png", validPng))
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sortOrder").value(0));

        byte[] validWebp = new byte[]{0x52, 0x49, 0x46, 0x46, 0x00, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50, 0x00};
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(new MockMultipartFile("file", "gallery-2.webp", "image/webp", validWebp))
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sortOrder").value(1));

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gallery.size()").value(2))
                .andExpect(jsonPath("$.gallery[0].sortOrder").value(0))
                .andExpect(jsonPath("$.gallery[1].sortOrder").value(1));
    }

    @Test
    void shouldProtectAdminMediaEndpoints() throws Exception {
        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile cover = new MockMultipartFile("file", "cover.jpg", "image/jpeg", validJpeg);
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", 1L).file(cover))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldDeleteGalleryImage() throws Exception {
        String token = loginAndGetToken();
        long projectId = createProject(token);
        byte[] validPng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile image = new MockMultipartFile("file", "galeria.png", "image/png", validPng);
        String response = mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/gallery", projectId)
                        .file(image)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long documentId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(delete("/api/v1/admin/projects/{projectId}/media/{documentId}", projectId, documentId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/media", projectId)
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gallery.size()").value(0));
    }

    @Test
    void shouldNotExposeUnpublishedProjectMediaPublicly() throws Exception {
        String token = loginAndGetToken();
        String created = mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectPayload("Media Oculto Terrum", "MOT-01", false)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode project = objectMapper.readTree(created);
        long projectId = project.get("id").asLong();
        String slug = project.get("slug").asText();

        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        mockMvc.perform(multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(new MockMultipartFile("file", "cover.jpg", "image/jpeg", validJpeg))
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/public/projects/{slug}/media", slug))
                .andExpect(status().isNotFound());
    }

    private long createProject(String token) throws Exception {
        String response = mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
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

    private String loginAndGetToken() {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        return jwtService.generateToken(new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPasswordHash(), user.isEnabled(), true, true, true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        ), user.getTokenVersion());
    }
}
