package com.terrum.projects.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.auth.security.JwtService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import com.terrum.leads.repository.LeadRepository;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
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

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private LotRepository lotRepository;

    @Autowired
    private LeadRepository leadRepository;

    @Test
    void shouldRejectAdminProjectCreationWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProjectPayload()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAdminProjectUpdateWithoutToken() throws Exception {
        mockMvc.perform(put("/api/v1/admin/projects/{id}", 1)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProjectPayload("Proyecto sin token", "ACTIVE")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAdminProjectDeleteWithoutToken() throws Exception {
        Project project = projectRepository.saveAndFlush(testProject("Proyecto sin auth"));

        mockMvc.perform(delete("/api/v1/admin/projects/{id}", project.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldFindProjectsWithValidToken() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(uniqueProjectPayload()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/admin/projects")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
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
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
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
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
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
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(uniqueProjectPayload()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        Long id = json.get("id").asLong();
        String slug = json.get("slug").asText();

        mockMvc.perform(get("/api/v1/admin/projects/{id}", id).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(put("/api/v1/admin/projects/{id}", id)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProjectPayload("Nombre Editado P1C", "SOLD_OUT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nombre Editado P1C"))
                .andExpect(jsonPath("$.status").value("SOLD_OUT"))
                .andExpect(jsonPath("$.slug").value(slug));

        mockMvc.perform(get("/api/v1/admin/projects/{id}", id).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLD_OUT"))
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void shouldRejectInvalidProjectStatusOnUpdate() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(put("/api/v1/admin/projects/{id}", 1)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProjectPayload("Estado Invalido", "ARCHIVED")))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void shouldRejectAdminProjectPageAboveOneThousandWithoutClamping() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(get("/api/v1/admin/projects")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("page", "1000")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1000));

        mockMvc.perform(get("/api/v1/admin/projects")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("page", "1001")
                        .param("size", "10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldDeleteEmptyProjectForSuperAdmin() throws Exception {
        Project project = projectRepository.saveAndFlush(testProject("Proyecto Eliminable Vacio"));

        mockMvc.perform(delete("/api/v1/admin/projects/{id}", project.getId()))
                .andExpect(status().isNoContent());

        assertFalse(projectRepository.existsById(project.getId()));
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldDeleteProjectWithLotsWithoutLeadsForSuperAdmin() throws Exception {
        Project project = testProject("Proyecto Eliminable Con Lotes");
        project.addLot(testLot("DEL-01"));
        project.addLot(testLot("DEL-02"));
        Project savedProject = projectRepository.saveAndFlush(project);
        Long firstLotId = savedProject.getLots().getFirst().getId();
        Long secondLotId = savedProject.getLots().get(1).getId();

        mockMvc.perform(delete("/api/v1/admin/projects/{id}", savedProject.getId()))
                .andExpect(status().isNoContent());

        assertFalse(projectRepository.existsById(savedProject.getId()));
        assertFalse(lotRepository.existsById(firstLotId));
        assertFalse(lotRepository.existsById(secondLotId));
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldRejectDeleteWhenProjectHasDirectLeadWithoutSqlLeakage() throws Exception {
        Project project = projectRepository.saveAndFlush(testProject("Proyecto Con Lead Directo"));
        leadRepository.saveAndFlush(testLead(project, null));

        mockMvc.perform(delete("/api/v1/admin/projects/{id}", project.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messages[0]").value("Este proyecto no puede eliminarse porque tiene contactos asociados."))
                .andExpect(content().string(not(containsString("constraint"))))
                .andExpect(content().string(not(containsString("SQL"))));
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldRejectDeleteWhenProjectHasLotLeadWithoutSqlLeakage() throws Exception {
        Project project = testProject("Proyecto Con Lead De Lote");
        project.addLot(testLot("LEAD-LOT-01"));
        Project savedProject = projectRepository.saveAndFlush(project);
        Lot lot = savedProject.getLots().getFirst();
        leadRepository.saveAndFlush(testLead(null, lot));

        mockMvc.perform(delete("/api/v1/admin/projects/{id}", savedProject.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messages[0]").value("Este proyecto no puede eliminarse porque tiene contactos asociados."))
                .andExpect(content().string(not(containsString("constraint"))))
                .andExpect(content().string(not(containsString("SQL"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN_TERRUM")
    void shouldRejectProjectDeleteForAdminTerrum() throws Exception {
        Project project = projectRepository.saveAndFlush(testProject("Proyecto Admin No Borra"));

        mockMvc.perform(delete("/api/v1/admin/projects/{id}", project.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldNotKeepLegacyDemoInventoryAfterCleanMigration() {
        assertFalse(projectRepository.findAll().stream().anyMatch(project ->
                project.getName().equals("Reserva Terrum Quimbaya") || project.getName().equals("Mirador del Valle")
        ));
        assertFalse(lotRepository.findAll().stream().anyMatch(lot ->
                lot.getCode().equals("A-01") || lot.getCode().equals("A-02") || lot.getCode().equals("B-07")
                        || lot.getCode().equals("M-01") || lot.getCode().equals("M-02")
        ));
    }

    private String loginAndGetToken() {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        return jwtService.generateToken(new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPasswordHash(), user.isEnabled(), true, true, true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        ), user.getTokenVersion());
    }

    private Project testProject(String name) {
        Project project = new Project();
        project.setName(name);
        project.setSlug(name.toLowerCase().replace(' ', '-') + "-" + System.nanoTime());
        project.setLocation("Armenia, Quindio");
        project.setDescription("Proyecto real usado para validar borrado seguro.");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("88000000.00"));
        project.setAreaRange("1000 m2 - 1800 m2");
        project.setPublished(true);
        return project;
    }

    private Lot testLot(String code) {
        Lot lot = new Lot();
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal("1200.00"));
        lot.setPrice(new BigDecimal("95000000.00"));
        lot.setStatus(LotStatus.AVAILABLE);
        return lot;
    }

    private Lead testLead(Project project, Lot lot) {
        Lead lead = new Lead();
        lead.setFullName("Contacto Real");
        lead.setPhone("3001234567");
        lead.setEmail("contacto@test.com");
        lead.setSource("WEB");
        lead.setStatus(LeadStatus.NEW);
        lead.setProject(project);
        lead.setLot(lot);
        return lead;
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
