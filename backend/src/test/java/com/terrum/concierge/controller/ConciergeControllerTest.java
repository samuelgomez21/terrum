package com.terrum.concierge.controller;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class ConciergeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projectRepository;

    @BeforeEach
    void setUp() {
        if (projectRepository.existsBySlug("concierge-endpoint-quimbaya")) {
            return;
        }
        Project project = new Project();
        project.setName("Endpoint Quimbaya");
        project.setSlug("concierge-endpoint-quimbaya");
        project.setLocation("Quimbaya, Quindio");
        project.setDescription("Proyecto endpoint Concierge");
        project.setShortDescription("Endpoint Concierge");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartingPrice(new BigDecimal("120000000"));
        project.setAreaRange("1800 m2 - 2200 m2");
        project.setPublished(true);
        project.setFeatured(true);
        project.setSortOrder(0);
        project.setMainImageUrl("https://example.com/endpoint.jpg");
        project.addLot(lot("CEQ-01", "2000", "140000000", LotStatus.AVAILABLE, "plano"));
        projectRepository.saveAndFlush(project);
    }

    @Test
    void shouldWorkWithoutJwtAndReturnRealResults() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Quiero un lote de 2000 metros en Quimbaya maximo 150 millones solo planos",
                                  "page": 0,
                                  "size": 6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").isNotEmpty())
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.intent.priceMax").value(150000000.00))
                .andExpect(jsonPath("$.intent.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.intent.propertyType").value("LOT"))
                .andExpect(jsonPath("$.results[0].projectName").value("Endpoint Quimbaya"))
                .andExpect(jsonPath("$.results[0].lotCode").value("CEQ-01"))
                .andExpect(jsonPath("$.results[0].pricePerSquareMeter").value(70000.00))
                .andExpect(jsonPath("$.results[0].available").value(true))
                .andExpect(jsonPath("$.results[0].published").doesNotExist())
                .andExpect(jsonPath("$.results[0].storageKey").doesNotExist())
                .andExpect(jsonPath("$.results[0]", not(hasKey("createdAt"))))
                .andExpect(jsonPath("$.page.page").value(0))
                .andExpect(jsonPath("$.page.size").value(6));
    }

    @Test
    void shouldRejectBlankMessage() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \",\"page\":0,\"size\":6}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectMessageLongerThanFiveHundredCharacters() throws Exception {
        String message = "a".repeat(501);

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + message + "\",\"page\":0,\"size\":6}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectSizeGreaterThanTwelve() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"lotes en Quimbaya\",\"page\":0,\"size\":13}"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldAllowPageTwentyRejectPageGreaterThanTwentyAndInvalidNestedIntentRange() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"lotes en Quimbaya","page":20,"size":6}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.page").value(20));

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"lotes en Quimbaya","page":21,"size":6}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message":"lotes en Quimbaya",
                                  "currentIntent":{"priceMin":200000000,"priceMax":100000000},
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectHugeNumericIntentValues() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message":"lotes en Quimbaya",
                                  "currentIntent":{"priceMax":1000000000000000000000,"areaMax":1000000000000000},
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRateLimitConciergeBySessionId() throws Exception {
        String sessionId = "session-rate-p1";
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/v1/public/concierge/messages")
                            .with(request -> { request.setRemoteAddr("10.40.0.10"); return request; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"sessionId":"%s","message":"lotes en Quimbaya","page":0,"size":1}
                                    """.formatted(sessionId)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(request -> { request.setRemoteAddr("10.40.0.10"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sessionId":"%s","message":"lotes en Quimbaya","page":0,"size":1}
                                """.formatted(sessionId)))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(org.springframework.http.HttpHeaders.RETRY_AFTER));
    }

    private Lot lot(String code, String area, String price, LotStatus status, String topography) {
        Lot lot = new Lot();
        lot.setCode(code);
        lot.setAreaSquareMeters(new BigDecimal(area));
        lot.setPrice(new BigDecimal(price));
        lot.setStatus(status);
        lot.setTopography(topography);
        lot.setCommercialNote("Nota publica endpoint");
        return lot;
    }
}
