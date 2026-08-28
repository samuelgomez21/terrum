package com.terrum.projects.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.auth.security.JwtService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.ProjectRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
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
class LotControllerTest {

    private static final String PUBLIC_LOTS_FIXTURE_SLUG = "fixture-lotes-publicos-terrum";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JwtService jwtService;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired ProjectRepository projectRepository;

    @BeforeEach
    void ensurePublicLotsFixture() {
        if (projectRepository.findBySlugAndPublishedTrue(PUBLIC_LOTS_FIXTURE_SLUG).isPresent()) {
            return;
        }

        Project project = new Project();
        project.setName("Fixture Lotes Públicos Terrum");
        project.setSlug(PUBLIC_LOTS_FIXTURE_SLUG);
        project.setLocation("Quimbaya, Quindio");
        project.setDescription("Fixture de prueba para validar lotes públicos sin inventario demo histórico.");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("95000000.00"));
        project.setAreaRange("1000 m2 - 1600 m2");
        project.setPublished(true);
        project.addLot(testLot("FL-01"));
        project.addLot(testLot("FL-02"));
        projectRepository.saveAndFlush(project);
    }

    @Test
    void shouldListPublicLotsWithPaginationAndAvailableFilter() throws Exception {
        mockMvc.perform(get("/api/v1/public/projects/{slug}/lots", PUBLIC_LOTS_FIXTURE_SLUG).param("status", "AVAILABLE").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectName").value("Fixture Lotes Públicos Terrum"))
                .andExpect(jsonPath("$.lots.size").value(1))
                .andExpect(jsonPath("$.lots.totalElements").value(2))
                .andExpect(jsonPath("$.lots.content[0].status").value("AVAILABLE"));
    }

    private Lot testLot(String code) {
        Lot lot = new Lot();
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal("1200.00"));
        lot.setPrice(new BigDecimal("95000000.00"));
        lot.setStatus(LotStatus.AVAILABLE);
        return lot;
    }

    @Test
    void shouldNotExposeLotsForUnpublishedProject() throws Exception {
        String token = loginAndGetToken();
        String response = createProject(token, "Proyecto Lotes Oculto", "PLO-01", false).andReturn().getResponse().getContentAsString();
        String slug = objectMapper.readTree(response).get("slug").asText();

        mockMvc.perform(get("/api/v1/public/projects/{slug}/lots", slug))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreateEditAndChangeLotStatusAsAdmin() throws Exception {
        String token = loginAndGetToken();
        Long projectId = objectMapper.readTree(createProject(token, "Proyecto Admin Lotes", "PAL-01", true).andReturn().getResponse().getContentAsString()).get("id").asLong();

        String created = mockMvc.perform(post("/api/v1/admin/projects/{projectId}/lots", projectId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PAL-02\",\"areaSquareMeters\":1300,\"price\":120000000,\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("PAL-02"))
                .andReturn().getResponse().getContentAsString();
        Long lotId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/v1/admin/projects/{projectId}/lots", projectId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PAL-02\",\"areaSquareMeters\":1400,\"price\":130000000,\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/admin/lots/{lotId}", lotId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PAL-03\",\"areaSquareMeters\":1400,\"price\":130000000,\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PAL-03"));

        mockMvc.perform(patch("/api/v1/admin/lots/{lotId}/status", lotId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SOLD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLD"));
    }

    @Test
    void shouldDeleteLotAsAdminAndRejectDeleteWithoutToken() throws Exception {
        String token = loginAndGetToken();
        Long projectId = objectMapper.readTree(createProject(token, "Proyecto Borra Lote", "PBL-01", true).andReturn().getResponse().getContentAsString()).get("id").asLong();
        String created = mockMvc.perform(post("/api/v1/admin/projects/{projectId}/lots", projectId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PBL-02\",\"areaSquareMeters\":1300,\"price\":120000000,\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long lotId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(delete("/api/v1/admin/lots/{lotId}", lotId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/v1/admin/lots/{lotId}", lotId).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/lots", projectId).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldRejectDeletingLotWithHistoricalLeads() throws Exception {
        String token = loginAndGetToken();
        String projectResponse = createProject(token, "Proyecto Lote Con Lead", "PLCL-01", true)
                .andReturn().getResponse().getContentAsString();
        Long projectId = objectMapper.readTree(projectResponse).get("id").asLong();
        Long lotId = objectMapper.readTree(projectResponse).get("lots").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Cliente Historico","phone":"3001234567","projectId":%d,"lotId":%d}
                                """.formatted(projectId, lotId)))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/admin/lots/{lotId}", lotId).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messages[0]").value("El lote no puede eliminarse porque tiene contactos asociados"));

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/lots", projectId).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/v1/admin/leads")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("search", "Cliente Historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lotId").value(lotId));
    }

    @Test
    void shouldSupportTopographyAndMultipleLotsInSameProject() throws Exception {
        String token = loginAndGetToken();
        Long projectId = objectMapper.readTree(createProject(token, "Proyecto Multi Lote", "PML-01", true).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/admin/projects/{projectId}/lots", projectId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PML-02\",\"areaSquareMeters\":1350,\"price\":125000000,\"status\":\"AVAILABLE\",\"topography\":\"ondulada\",\"commercialNote\":\"Vista al valle\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topography").value("ondulada"))
                .andExpect(jsonPath("$.commercialNote").value("Vista al valle"));

        mockMvc.perform(get("/api/v1/admin/projects/{projectId}/lots", projectId)
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void shouldKeepRejectingDuplicateLotCodeInSameProject() throws Exception {
        String token = loginAndGetToken();
        Long projectId = objectMapper.readTree(createProject(token, "Proyecto Codigo Duplicado", "PCD-01", true).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/admin/projects/{projectId}/lots", projectId)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"pcd-01\",\"areaSquareMeters\":1400,\"price\":130000000,\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isBadRequest());
    }

    private org.springframework.test.web.servlet.ResultActions createProject(String token, String name, String lotCode, boolean published) throws Exception {
        return mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"%s","location":"Armenia, Quindio","description":"Proyecto de prueba P1C.","status":"ACTIVE","startingPrice":100000000,"areaRange":"1000 m2 - 1500 m2","published":%s,"lots":[{"code":"%s","areaSquareMeters":1000,"price":100000000,"status":"AVAILABLE"}]}
                        """.formatted(name, published, lotCode)))
                .andExpect(status().isCreated());
    }

    private String loginAndGetToken() {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        return jwtService.generateToken(new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPasswordHash(), user.isEnabled(), true, true, true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        ), user.getTokenVersion());
    }
}
