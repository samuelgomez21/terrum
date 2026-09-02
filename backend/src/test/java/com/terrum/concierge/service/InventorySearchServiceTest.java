package com.terrum.concierge.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.terrum.concierge.dto.ConciergeResultResponse;
import com.terrum.concierge.model.ConciergeSort;
import com.terrum.concierge.model.PropertyType;
import com.terrum.concierge.model.SearchIntent;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import com.terrum.projects.repository.ProjectRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InventorySearchServiceTest {

    @Autowired
    private InventorySearchService inventorySearchService;

    @Autowired
    private ProjectRepository projectRepository;

    @BeforeEach
    void setUp() {
        projectRepository.save(publishedProject("Inventory Concierge Quimbaya", "inventory-concierge-quimbaya", "Quimbaya, Quindio", true,
                lot("CQ-01", "2000", "140000000", LotStatus.AVAILABLE, "plano"),
                lot("CQ-02", "2500", "180000000", LotStatus.SOLD, "ondulada")));
        projectRepository.save(publishedProject("Inventory Concierge Armenia", "inventory-concierge-armenia", "Armenia, Quindio", false,
                lot("CA-01", "1600", "90000000", LotStatus.AVAILABLE, "inclinado"),
                lot("CA-02", "2200", "130000000", LotStatus.AVAILABLE, "plano")));
        projectRepository.save(unpublishedProject());
        projectRepository.flush();
    }

    @Test
    void shouldSupportAllOptionalFiltersAsNull() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, null, null, null, null, null, null, null, null, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode)
                .contains("CQ-01", "CA-01", "CA-02")
                .doesNotContain("CQ-02", "CO-01");
    }

    @Test
    void shouldExposePublishedAvailableLotsByDefault() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent(null, null, null, null, null, null, null, null, "Inventory"), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode)
                .contains("CQ-01", "CA-01", "CA-02")
                .doesNotContain("CQ-02", "CO-01");
    }

    @Test
    void shouldFilterByAreaOnly() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, null, new BigDecimal("2100"), null, null, null, null, null, null, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CA-02");
    }

    @Test
    void shouldFilterByArea() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent(null, null, new BigDecimal("1900"), new BigDecimal("2100"), null, null, null, null, "Inventory"), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CQ-01");
    }

    @Test
    void shouldFilterByPriceOnly() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, null, null, null, new BigDecimal("100000000"), new BigDecimal("150000000"), null, null, null, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CQ-01", "CA-02");
    }

    @Test
    void shouldFilterByPrice() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent(null, null, null, null, null, new BigDecimal("100000000"), null, null, "Inventory"), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).containsExactly("CA-01");
    }

    @Test
    void shouldTreatPercentAndUnderscoreAsLiteralTextInLocation() {
        Page<ConciergeResultResponse> percentResults = inventorySearchService.search(fullIntent(null, "Quim%", null, null, null, null, null, null, null, null, null), 0, 12);
        Page<ConciergeResultResponse> underscoreResults = inventorySearchService.search(fullIntent(null, "Quim_aya", null, null, null, null, null, null, null, null, null), 0, 12);

        assertThat(percentResults.getContent()).isEmpty();
        assertThat(underscoreResults.getContent()).isEmpty();
    }

    @Test
    void shouldFilterByLocation() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent("Quimbaya", null, null, null, null, null, null, null, "Inventory"), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CQ-01");
    }

    @Test
    void shouldFilterByProjectOnly() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, null, null, null, null, null, null, "armenia", null, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CA-01", "CA-02");
    }

    @Test
    void shouldFilterBySearchTextOnly() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent("armenia", null, null, null, null, null, null, null, null, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).containsExactly("CA-01", "CA-02");
    }

    @Test
    void shouldFilterByTopography() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent(null, "plano", null, null, null, null, null, null, "Inventory"), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CQ-01", "CA-02");
    }

    @Test
    void shouldFilterBySeveralCriteriaCombined() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, "Quindio", new BigDecimal("1500"), new BigDecimal("2100"), new BigDecimal("80000000"), new BigDecimal("150000000"), "plan", null, true, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).contains("CQ-01");
    }

    @Test
    void shouldReturnNoResultsWhenFiltersDoNotMatch() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, "No existe", null, null, null, null, null, null, null, null, null), 0, 12);

        assertThat(results.getContent()).isEmpty();
        assertThat(results.getTotalElements()).isZero();
    }

    @Test
    void shouldKeepPublishedRestrictionEvenWhenFiltersMatchUnpublishedLot() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(fullIntent(null, "Oculto", null, null, null, null, null, null, null, null, null), 0, 12);

        assertThat(results.getContent()).extracting(ConciergeResultResponse::lotCode).doesNotContain("CO-01");
    }

    @Test
    void shouldSortByLargestAndCheapest() {
        Page<ConciergeResultResponse> largest = inventorySearchService.search(intent(null, null, null, null, null, null, null, ConciergeSort.LARGEST, "Inventory"), 0, 12);
        Page<ConciergeResultResponse> cheapest = inventorySearchService.search(intent(null, null, null, null, null, null, null, ConciergeSort.PRICE_ASC, "Inventory"), 0, 12);

        assertThat(largest.getContent().getFirst().lotCode()).isEqualTo("CA-02");
        assertThat(cheapest.getContent().getFirst().lotCode()).isEqualTo("CA-01");
    }

    @Test
    void shouldPaginateResults() {
        Page<ConciergeResultResponse> results = inventorySearchService.search(intent(null, null, null, null, null, null, null, ConciergeSort.PRICE_ASC, "Inventory"), 0, 1);

        assertThat(results.getSize()).isEqualTo(1);
        assertThat(results.getTotalElements()).isGreaterThanOrEqualTo(3);
        assertThat(results.getContent()).hasSize(1);
    }

    private SearchIntent intent(String location, String topography, BigDecimal areaMin, BigDecimal areaMax, BigDecimal priceMin, BigDecimal priceMax, LotStatus status, ConciergeSort sort, String project) {
        return new SearchIntent(null, location, priceMin, priceMax, areaMin, areaMax, topography, null, null, status, project, null, sort, PropertyType.LOT);
    }

    private SearchIntent fullIntent(String searchText, String location, BigDecimal areaMin, BigDecimal areaMax, BigDecimal priceMin, BigDecimal priceMax, String topography, String project, Boolean featured, LotStatus status, ConciergeSort sort) {
        return new SearchIntent(searchText, location, priceMin, priceMax, areaMin, areaMax, topography, null, null, status, project, featured, sort, PropertyType.LOT);
    }

    private Project publishedProject(String name, String slug, String location, boolean featured, Lot... lots) {
        Project project = baseProject(name, slug, location);
        project.setFeatured(featured);
        project.setPublished(true);
        for (Lot lot : lots) {
            project.addLot(lot);
        }
        return project;
    }

    private Project unpublishedProject() {
        Project project = baseProject("Inventory Concierge Oculto", "inventory-concierge-oculto", "Quimbaya, Quindio");
        project.setPublished(false);
        project.addLot(lot("CO-01", "2000", "100000000", LotStatus.AVAILABLE, "plano"));
        return project;
    }

    private Project baseProject(String name, String slug, String location) {
        Project project = new Project();
        project.setName(name);
        project.setSlug(slug);
        project.setLocation(location);
        project.setDescription("Proyecto de prueba Concierge");
        project.setShortDescription("Prueba Concierge");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("90000000"));
        project.setAreaRange("1500 m2 - 2500 m2");
        project.setSortOrder(0);
        project.setMainImageUrl("https://example.com/cover.jpg");
        return project;
    }

    private Lot lot(String code, String area, String price, LotStatus status, String topography) {
        Lot lot = new Lot();
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal(area));
        lot.setPrice(new BigDecimal(price));
        lot.setStatus(status);
        lot.setTopography(topography);
        lot.setCommercialNote("Nota publica");
        return lot;
    }
}
