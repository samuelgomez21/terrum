package com.terrum.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.terrum.concierge.dto.ConciergeResultResponse;
import com.terrum.concierge.model.SearchIntent;
import com.terrum.concierge.service.InventorySearchService;
import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import com.terrum.leads.service.LeadService;
import com.terrum.projects.dto.UpsertLotRequest;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.projects.service.AdminLotService;
import com.terrum.projects.service.AdminProjectService;
import com.terrum.projects.service.PublicProjectService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.users.service.UserAccountService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.server.ResponseStatusException;

class PostgresQueryRegressionIT extends AbstractPostgresIntegrationTest {

    @Autowired private InventorySearchService inventorySearchService;
    @Autowired private PublicProjectService publicProjectService;
    @Autowired private AdminProjectService adminProjectService;
    @Autowired private AdminLotService adminLotService;
    @Autowired private LeadService leadService;
    @Autowired private UserAccountService userAccountService;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private LotRepository lotRepository;
    @Autowired private UserAccountRepository userAccountRepository;

    @Test
    void shouldRunConciergeFiltersInPostgresWithoutLowerByteaRegression() {
        Project project = validProject("concierge-quim-literals");
        project.setName("Concierge Quim%_! Verde");
        project.setLocation("Quim!baya, Quindio");
        project.setFeatured(true);
        Lot target = validLot(project, "CQ%_!01");
        target.setTopography("pla_no!");
        target.setAreaSquareMeters(new BigDecimal("1800.00"));
        target.setPrice(new BigDecimal("120000000.00"));
        project.addLot(target);
        Project other = validProject("concierge-armenia");
        other.setName("Concierge Armenia");
        other.setLocation("Armenia, Quindio");
        other.addLot(validLot(other, "CA-01"));
        projectRepository.saveAndFlush(project);
        projectRepository.saveAndFlush(other);

        assertConciergeContains(fullIntent(null, null, null, null, null, null, null, null, null), "CQ%_!01", "CA-01");
        assertConciergeContains(fullIntent(null, "Quim!baya", null, null, null, null, null, null, null), "CQ%_!01");
        assertConciergeContains(fullIntent(null, null, null, null, null, null, "pla_no!", null, null), "CQ%_!01");
        assertConciergeContains(fullIntent(null, null, null, null, null, null, null, "Quim%_!", null), "CQ%_!01");
        assertConciergeContains(fullIntent("CQ%_!", null, null, null, null, null, null, null, null), "CQ%_!01");
        assertConciergeContains(fullIntent(null, "Quim!baya", new BigDecimal("1700"), new BigDecimal("1900"),
                new BigDecimal("100000000"), new BigDecimal("130000000"), "pla_no!", "Quim%_!", true), "CQ%_!01");
        assertConciergeContains(fullIntent(null, null, null, null, new BigDecimal("119000000"), new BigDecimal("121000000"), null, null, null), "CQ%_!01");
        assertConciergeContains(fullIntent(null, null, new BigDecimal("1799"), new BigDecimal("1801"), null, null, null, null, null), "CQ%_!01");
    }

    @Test
    void shouldRunProjectLotLeadAndUserSearchesInPostgresWithoutLowerByteaRegression() {
        Project project = validProject("query-regression-quim-literals");
        project.setName("Proyecto Query Quim%_!");
        project.setLocation("Quim!baya, Quindio");
        project = projectRepository.saveAndFlush(project);
        Lot lot = lotRepository.saveAndFlush(validLot(project, "L-%_!"));
        Lead lead = validLead(project, lot);
        lead.setFullName("Lead Quim%_!");
        lead.setPhone("300!000%_!");
        jdbcTemplate.update("""
                insert into leads (full_name, phone, email, message, source, status, project_id, lot_id)
                values (?, ?, ?, ?, 'WEB', 'NEW', ?, ?)
                """, lead.getFullName(), lead.getPhone(), "lead.literal@terrum.test", "Mensaje literal", project.getId(), lot.getId());
        UserAccount user = validUser("literal-user@terrum.test");
        user.setFullName("Usuario Quim%_!");
        userAccountRepository.saveAndFlush(user);

        assertThatCode(() -> publicProjectService.findPublicProjects(null, null, null, null, 0, 10)).doesNotThrowAnyException();
        assertThat(publicProjectService.findPublicProjects("Quim%_!", null, null, null, 0, 10).content())
                .extracting("name")
                .contains("Proyecto Query Quim%_!");
        assertThat(publicProjectService.findPublicProjects(null, "Quim!baya", null, null, 0, 10).content())
                .extracting("slug")
                .contains("query-regression-quim-literals");
        assertThat(adminProjectService.findProjects("Quim%_!", ProjectStatus.ACTIVE, 0, 10).content())
                .extracting("name")
                .contains("Proyecto Query Quim%_!");
        assertThat(publicProjectService.findPublicLotsByProjectSlug(project.getSlug(), null, null, null, null, null, "L-%_!", 0, 10).lots().content())
                .extracting("code")
                .contains("L-%_!");
        assertThat(adminLotService.findLots(project.getId(), null, "L-%_!", 0, 10).content())
                .extracting("code")
                .contains("L-%_!");
        assertThat(leadService.findAdminLeads(LeadStatus.NEW, project.getId(), "Quim%_!", 0, 10).content())
                .extracting("fullName")
                .contains("Lead Quim%_!");
        assertThat(userAccountService.findUsers("Quim%_!", null, null, 0, 10, UserRole.SUPER_ADMIN).content())
                .extracting("fullName")
                .contains("Usuario Quim%_!");
    }

    @Test
    void shouldTreatPercentUnderscoreAndBangAsLiteralInputInPostgresLikeQueries() {
        Project project = validProject("like-literals-postgres");
        project.setName("Proyecto Literal %_!");
        project.setLocation("Quim!ba %, Quindio");
        Lot lot = validLot(project, "LOT-%_!");
        project.addLot(lot);
        projectRepository.saveAndFlush(project);
        UserAccount user = validUser("like-literals@terrum.test");
        user.setFullName("Usuario Literal %_!");
        userAccountRepository.saveAndFlush(user);

        assertThat(publicProjectService.findPublicProjects("%_!", null, null, null, 0, 10).content())
                .extracting("slug")
                .contains("like-literals-postgres");
        assertThat(publicProjectService.findPublicProjects(null, "!ba %", null, null, 0, 10).content())
                .extracting("slug")
                .contains("like-literals-postgres");
        assertThat(adminLotService.findLots(project.getId(), null, "%_!", 0, 10).content())
                .extracting("code")
                .contains("LOT-%_!");
        assertThat(userAccountService.findUsers("%_!", null, null, 0, 10, UserRole.SUPER_ADMIN).content())
                .extracting("fullName")
                .contains("Usuario Literal %_!");
    }

    @Test
    void shouldDeleteLotWithoutLeadAndRejectDeleteLotWithLeadInPostgres() {
        Project project = projectRepository.saveAndFlush(validProject("delete-lot-postgres"));
        Lot lotWithoutLead = lotRepository.saveAndFlush(validLot(project, "DL-01"));
        Lot lotWithLead = lotRepository.saveAndFlush(validLot(project, "DL-02"));
        jdbcTemplate.update("""
                insert into leads (full_name, phone, email, message, source, status, project_id, lot_id)
                values ('Lead con lote', '3000000000', 'lead-delete@terrum.test', 'No borrar historico', 'WEB', 'NEW', ?, ?)
                """, project.getId(), lotWithLead.getId());

        adminLotService.deleteLot(lotWithoutLead.getId());

        assertThat(lotRepository.existsById(lotWithoutLead.getId())).isFalse();
        assertThatThrownBy(() -> adminLotService.deleteLot(lotWithLead.getId()))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode().value())
                .isEqualTo(409);
        assertThat(lotRepository.existsById(lotWithLead.getId())).isTrue();
        Integer leadCount = jdbcTemplate.queryForObject("select count(*) from leads where lot_id = ?", Integer.class, lotWithLead.getId());
        assertThat(leadCount).isEqualTo(1);
    }

    private void assertConciergeContains(SearchIntent intent, String... lotCodes) {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent, 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains(lotCodes);
    }

    private SearchIntent fullIntent(String searchText, String location, BigDecimal areaMin, BigDecimal areaMax,
                                    BigDecimal priceMin, BigDecimal priceMax, String topography, String project,
                                    Boolean featured) {
        return new SearchIntent(searchText, location, priceMin, priceMax, areaMin, areaMax, topography,
                null, null, LotStatus.AVAILABLE, project, featured, null, null);
    }
}
