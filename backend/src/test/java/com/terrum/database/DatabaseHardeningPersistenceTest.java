package com.terrum.database;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import com.terrum.leads.repository.LeadRepository;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectDocument;
import com.terrum.projects.entity.ProjectDocumentType;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectDocumentRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabaseHardeningPersistenceTest {

    @Autowired private ProjectRepository projectRepository;
    @Autowired private LotRepository lotRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private ProjectDocumentRepository projectDocumentRepository;

    @Test
    void shouldRejectInvalidLeadSourceAtDatabaseLevel() {
        Lead lead = new Lead();
        lead.setFullName("Lead Fuente Invalida");
        lead.setPhone("3000000000");
        lead.setSource("WHATSAPP_CLIENT_CONTROLLED");
        lead.setStatus(LeadStatus.NEW);

        assertThatThrownBy(() -> leadRepository.saveAndFlush(lead))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNegativeProjectStartingPriceAtDatabaseLevel() {
        Project project = validProject("precio-negativo");
        project.setStartingPrice(new BigDecimal("-1.00"));

        assertThatThrownBy(() -> projectRepository.saveAndFlush(project))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNegativeLotPriceAtDatabaseLevel() {
        Project project = projectRepository.saveAndFlush(validProject("lote-precio-negativo"));
        Lot lot = validLot(project, "NEG-PRICE");
        lot.setPrice(new BigDecimal("-1.00"));

        assertThatThrownBy(() -> lotRepository.saveAndFlush(lot))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectZeroLotAreaAtDatabaseLevel() {
        Project project = projectRepository.saveAndFlush(validProject("lote-area-cero"));
        Lot lot = validLot(project, "ZERO-AREA");
        lot.setAreaSquareMeters(BigDecimal.ZERO);

        assertThatThrownBy(() -> lotRepository.saveAndFlush(lot))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNegativeProjectSortOrderAtDatabaseLevel() {
        Project project = validProject("project-sort-negativo");
        project.setSortOrder(-1);

        assertThatThrownBy(() -> projectRepository.saveAndFlush(project))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNegativeProjectDocumentSortOrderAtDatabaseLevel() {
        Project project = projectRepository.saveAndFlush(validProject("document-sort-negativo"));
        ProjectDocument document = validDocument(project);
        document.setSortOrder(-1);

        assertThatThrownBy(() -> projectDocumentRepository.saveAndFlush(document))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNegativeProjectDocumentSizeAtDatabaseLevel() {
        Project project = projectRepository.saveAndFlush(validProject("document-size-negativo"));
        ProjectDocument document = validDocument(project);
        document.setSizeBytes(-1L);

        assertThatThrownBy(() -> projectDocumentRepository.saveAndFlush(document))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectCaseInsensitiveDuplicateUserEmailAtDatabaseLevel() {
        String suffix = UUID.randomUUID().toString();
        userAccountRepository.saveAndFlush(validUser("Admin" + suffix + "@terrum.test"));

        assertThatThrownBy(() -> userAccountRepository.saveAndFlush(validUser("admin" + suffix + "@terrum.test")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectCaseInsensitiveDuplicateLotCodeWithinSameProjectAtDatabaseLevel() {
        Project project = projectRepository.saveAndFlush(validProject("codigo-lote-duplicado"));
        lotRepository.saveAndFlush(validLot(project, "A-01"));

        assertThatThrownBy(() -> lotRepository.saveAndFlush(validLot(project, "a-01")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldAllowSameLotCodeInDifferentProjectsAtDatabaseLevel() {
        Project firstProject = projectRepository.saveAndFlush(validProject("codigo-lote-proyecto-a"));
        Project secondProject = projectRepository.saveAndFlush(validProject("codigo-lote-proyecto-b"));

        assertThatCode(() -> {
            lotRepository.saveAndFlush(validLot(firstProject, "A-01"));
            lotRepository.saveAndFlush(validLot(secondProject, "a-01"));
        }).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectCaseInsensitiveDuplicateProjectSlugAtDatabaseLevel() {
        projectRepository.saveAndFlush(validProject("slug-case"));

        assertThatThrownBy(() -> projectRepository.saveAndFlush(validProject("Slug-Case")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Project validProject(String slug) {
        Project project = new Project();
        project.setName("Proyecto " + slug);
        project.setSlug(slug);
        project.setLocation("Armenia, Quindio");
        project.setDescription("Proyecto de prueba para hardening de base de datos.");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("100000000.00"));
        project.setAreaRange("1000 m2 - 1500 m2");
        project.setFeatured(false);
        project.setPublished(true);
        project.setSortOrder(0);
        return project;
    }

    private Lot validLot(Project project, String code) {
        Lot lot = new Lot();
        lot.setProject(project);
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal("1000.00"));
        lot.setPrice(new BigDecimal("100000000.00"));
        lot.setStatus(LotStatus.AVAILABLE);
        return lot;
    }

    private ProjectDocument validDocument(Project project) {
        ProjectDocument document = new ProjectDocument();
        document.setProject(project);
        document.setType(ProjectDocumentType.GALLERY_IMAGE);
        document.setStorageKey("projects/" + project.getId() + "/gallery_image/" + UUID.randomUUID() + ".jpg");
        document.setPublicUrl("http://localhost/media/" + document.getStorageKey());
        document.setOriginalFilename("foto.jpg");
        document.setContentType("image/jpeg");
        document.setSizeBytes(100L);
        document.setSortOrder(0);
        return document;
    }

    private UserAccount validUser(String email) {
        UserAccount user = new UserAccount();
        user.setFullName("Usuario Hardening");
        user.setEmail(email);
        user.setPasswordHash("hash-no-real-de-test");
        user.setRole(UserRole.VENDEDOR);
        user.setEnabled(true);
        user.markCreated(OffsetDateTime.now());
        return user;
    }
}
