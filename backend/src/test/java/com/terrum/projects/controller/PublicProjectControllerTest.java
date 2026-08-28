package com.terrum.projects.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicProjectControllerTest {

    private static final String PUBLIC_FIXTURE_SLUG = "fixture-publico-terrum";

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

    @BeforeEach
    void ensurePublicFixture() {
        if (projectRepository.findBySlugAndPublishedTrue(PUBLIC_FIXTURE_SLUG).isPresent()) {
            return;
        }

        Project project = new Project();
        project.setName("Fixture Público Terrum");
        project.setSlug(PUBLIC_FIXTURE_SLUG);
        project.setLocation("Quimbaya, Quindio");
        project.setDescription("Fixture de prueba para validar catálogo público sin depender de inventario demo histórico.");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("99000000.00"));
        project.setAreaRange("1000 m2 - 1600 m2");
        project.setPublished(true);
        project.addLot(testLot("FX-01"));
        project.addLot(testLot("FX-02"));
        projectRepository.saveAndFlush(project);
    }

    @Test
    void shouldExposePublicProjectCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/public/projects")
                        .param("search", "Fixture Público Terrum")
                        .param("page", "0")
                        .param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.name == 'Fixture Público Terrum')]").exists())
                .andExpect(jsonPath("$.content[?(@.name == 'Fixture Público Terrum')].availableLots").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12));
    }

    @Test
    void shouldGenerateUniqueSlugForNewProjects() throws Exception {
        String token = loginAndGetToken();

        createProject(token, duplicateSlugPayload("Reserva Terrum Café", "RTC-01"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("reserva-terrum-cafe"));

        createProject(token, duplicateSlugPayload("Reserva Terrum Café", "RTC-02"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("reserva-terrum-cafe-2"));
    }

    @Test
    void shouldNotChangeSlugWhenNameChanges() throws Exception {
        String token = loginAndGetToken();
        String response = createProject(token, duplicateSlugPayload("Slug Persistente Terrum", "SPT-01"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        Long projectId = json.get("id").asLong();
        String originalSlug = json.get("slug").asText();

        Project project = projectRepository.findById(projectId).orElseThrow();
        project.setName("Nombre Comercial Editado");
        projectRepository.saveAndFlush(project);

        mockMvc.perform(get("/api/v1/public/projects/{slug}", originalSlug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(originalSlug))
                .andExpect(jsonPath("$.name").value("Nombre Comercial Editado"));
    }

    @Test
    void shouldExposeOnlyPublishedProjectsInPublicCatalog() throws Exception {
        String token = loginAndGetToken();
        createProject(token, unpublishedProjectPayload()).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/public/projects").param("search", "Proyecto Oculto P1B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldSupportPublicPaginationAndFilters() throws Exception {
        String token = loginAndGetToken();
        createProject(token, featuredProjectPayload()).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/public/projects")
                        .param("search", "Filtro Destacado P1B")
                        .param("featured", "true")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Filtro Destacado P1B"))
                .andExpect(jsonPath("$.content[0].featured").value(true))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldExposePublishedProjectDetailBySlug() throws Exception {
        mockMvc.perform(get("/api/v1/public/projects/{slug}", PUBLIC_FIXTURE_SLUG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(PUBLIC_FIXTURE_SLUG))
                .andExpect(jsonPath("$.availableLots").value(2));
    }

    @Test
    void shouldNotExposeUnpublishedProjectBySlug() throws Exception {
        String token = loginAndGetToken();
        String response = createProject(token, unpublishedProjectPayload())
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String slug = objectMapper.readTree(response).get("slug").asText();

        mockMvc.perform(get("/api/v1/public/projects/{slug}", slug))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldExposePublicMediaForPublishedProject() throws Exception {
        String token = loginAndGetToken();
        String response = createProject(token, duplicateSlugPayload("Media Publico Terrum", "MPT-01"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode project = objectMapper.readTree(response);
        Long projectId = project.get("id").asLong();
        String slug = project.get("slug").asText();

        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/admin/projects/{projectId}/media/cover", projectId)
                        .file(new MockMultipartFile("file", "cover.jpg", "image/jpeg", validJpeg))
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/public/projects/{slug}/media", slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cover.type").value("COVER"))
                .andExpect(jsonPath("$.cover.fileKind").value("IMAGE"))
                .andExpect(jsonPath("$.cover.url").value(org.hamcrest.Matchers.containsString("/api/v1/public/media/projects/")));
    }

    @Test
    void shouldReturnNotFoundForUnknownSlug() throws Exception {
        mockMvc.perform(get("/api/v1/public/projects/no-existe-p1b"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectPublicPageAboveOneHundredWithoutClamping() throws Exception {
        mockMvc.perform(get("/api/v1/public/projects")
                        .param("page", "100")
                        .param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(100));

        mockMvc.perform(get("/api/v1/public/projects")
                        .param("page", "101")
                        .param("size", "12"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectPublicLotsPageAboveOneHundredWithoutClamping() throws Exception {
        mockMvc.perform(get("/api/v1/public/projects/{slug}/lots", PUBLIC_FIXTURE_SLUG)
                        .param("page", "100")
                        .param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lots.page").value(100));

        mockMvc.perform(get("/api/v1/public/projects/{slug}/lots", PUBLIC_FIXTURE_SLUG)
                        .param("page", "101")
                        .param("size", "12"))
                .andExpect(status().isBadRequest());
    }

    private Lot testLot(String code) {
        Lot lot = new Lot();
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal("1200.00"));
        lot.setPrice(new BigDecimal("99000000.00"));
        lot.setStatus(LotStatus.AVAILABLE);
        return lot;
    }

    private org.springframework.test.web.servlet.ResultActions createProject(String token, String payload) throws Exception {
        return mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload));
    }

    private String loginAndGetToken() {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        return jwtService.generateToken(new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPasswordHash(), user.isEnabled(), true, true, true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        ), user.getTokenVersion());
    }

    private String duplicateSlugPayload(String name, String lotCode) {
        return """
                {
                  "name": "%s",
                  "location": "Quimbaya, Quindio",
                  "description": "Proyecto para validar reglas comerciales de slug.",
                  "shortDescription": "Resumen comercial de prueba.",
                  "status": "ACTIVE",
                  "startingPrice": 101000000,
                  "areaRange": "1000 m2 - 1600 m2",
                  "published": true,
                  "lots": [{ "code": "%s", "areaSquareMeters": 1000, "price": 101000000, "status": "AVAILABLE" }]
                }
                """.formatted(name, lotCode);
    }

    private String unpublishedProjectPayload() {
        return """
                {
                  "name": "Proyecto Oculto P1B",
                  "location": "Armenia, Quindio",
                  "description": "Proyecto administrativo que no debe exponerse publicamente.",
                  "status": "ACTIVE",
                  "startingPrice": 110000000,
                  "areaRange": "1200 m2 - 1800 m2",
                  "published": false,
                  "lots": [{ "code": "OP1B-01", "areaSquareMeters": 1200, "price": 110000000, "status": "AVAILABLE" }]
                }
                """;
    }

    private String featuredProjectPayload() {
        return """
                {
                  "name": "Filtro Destacado P1B",
                  "location": "Montenegro, Quindio",
                  "description": "Proyecto destacado para validar filtros publicos.",
                  "shortDescription": "Proyecto destacado filtrable.",
                  "status": "ACTIVE",
                  "startingPrice": 130000000,
                  "areaRange": "1300 m2 - 1900 m2",
                  "featured": true,
                  "published": true,
                  "sortOrder": 1,
                  "mainImageUrl": "https://example.com/proyecto.jpg",
                  "metaTitle": "Filtro Destacado P1B",
                  "metaDescription": "Metadata de prueba para proyecto destacado.",
                  "lots": [{ "code": "FDP1B-01", "areaSquareMeters": 1300, "price": 130000000, "status": "AVAILABLE" }]
                }
                """;
    }
}
