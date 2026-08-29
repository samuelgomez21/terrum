package com.terrum.database;

import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectDocument;
import com.terrum.projects.entity.ProjectDocumentType;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@ActiveProfiles("postgres-it")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
abstract class AbstractPostgresIntegrationTest {

    private static final String POSTGRES_IMAGE = "postgres:16-alpine";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(POSTGRES_IMAGE)
            .withDatabaseName("terrum_it")
            .withUsername("terrum_it")
            .withPassword("terrum_it");

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("terrum.security.jwt-secret", () -> "postgres-it-secret-key-that-is-at-least-32-characters");
        registry.add("terrum.security.jwt-expiration-minutes", () -> "60");
        registry.add("terrum.security.admin-email", () -> "superadmin-postgres-it@terrum.local");
        registry.add("terrum.security.admin-password", () -> "SuperAdminPostgresIt123*");
        registry.add("terrum.security.allowed-origins", () -> "http://localhost");
        registry.add("terrum.security.trust-forwarded-headers", () -> "false");
    }

    @BeforeEach
    void cleanDatabaseData() {
        jdbcTemplate.update("delete from identity_audit_events");
        jdbcTemplate.update("delete from user_invitations");
        jdbcTemplate.update("delete from password_reset_tokens");
        jdbcTemplate.update("delete from two_factor_challenges");
        jdbcTemplate.update("delete from leads");
        jdbcTemplate.update("delete from project_documents");
        jdbcTemplate.update("delete from lots");
        jdbcTemplate.update("delete from projects");
        jdbcTemplate.update("delete from users where email <> ?", "superadmin-postgres-it@terrum.local");
    }

    protected Project validProject(String slug) {
        Project project = new Project();
        project.setName("Proyecto " + slug);
        project.setSlug(slug);
        project.setLocation("Quimbaya, Quindio");
        project.setDescription("Proyecto de prueba PostgreSQL integration.");
        project.setShortDescription("Prueba PostgreSQL");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("100000000.00"));
        project.setAreaRange("1000 m2 - 1500 m2");
        project.setFeatured(false);
        project.setPublished(true);
        project.setSortOrder(0);
        return project;
    }

    protected Lot validLot(Project project, String code) {
        Lot lot = new Lot();
        lot.setProject(project);
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal("1000.00"));
        lot.setPrice(new BigDecimal("100000000.00"));
        lot.setStatus(LotStatus.AVAILABLE);
        lot.setTopography("plano");
        lot.setCommercialNote("Disponible para prueba PostgreSQL");
        return lot;
    }

    protected Lead validLead(Project project, Lot lot) {
        Lead lead = new Lead();
        lead.setFullName("Lead PostgreSQL");
        lead.setPhone("3000000000");
        lead.setEmail("lead-" + UUID.randomUUID() + "@terrum.test");
        lead.setMessage("Interesado en lote");
        lead.setSource("WEB");
        lead.setStatus(LeadStatus.NEW);
        lead.setProject(project);
        lead.setLot(lot);
        return lead;
    }

    protected ProjectDocument validDocument(Project project) {
        ProjectDocument document = new ProjectDocument();
        document.setProject(project);
        document.setType(ProjectDocumentType.GALLERY_IMAGE);
        document.setStorageKey("projects/it/gallery/" + UUID.randomUUID() + ".jpg");
        document.setPublicUrl("http://localhost/media/" + document.getStorageKey());
        document.setOriginalFilename("foto.jpg");
        document.setContentType("image/jpeg");
        document.setSizeBytes(100L);
        document.setSortOrder(0);
        return document;
    }

    protected UserAccount validUser(String email) {
        UserAccount user = new UserAccount();
        user.setFullName("Usuario PostgreSQL");
        user.setEmail(email);
        user.setPasswordHash("hash-no-real-de-test");
        user.setRole(UserRole.VENDEDOR);
        user.setEnabled(true);
        user.markCreated(OffsetDateTime.now());
        return user;
    }
}
