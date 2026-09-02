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
        project.addLot(lot("CEQ-02", "2500", "145000000", LotStatus.AVAILABLE, "ondulado"));
        projectRepository.saveAndFlush(project);
    }

    @Test
    void shouldWorkWithoutJwtAndWithoutCsrfAndReturnRealResults() throws Exception {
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
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.intent.priceMax").value(150000000.00))
                .andExpect(jsonPath("$.intent.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.intent.propertyType").value("LOT"))
                .andExpect(jsonPath("$.results[0].projectName").value("Endpoint Quimbaya"))
                .andExpect(jsonPath("$.results[0].lotCode").value("CEQ-01"))
                .andExpect(jsonPath("$.results[0].pricePerSquareMeter").value(70000.00))
                .andExpect(jsonPath("$.results[0].available").value(true))
                .andExpect(jsonPath("$.filters").isArray())
                .andExpect(jsonPath("$.quickReplies").isArray())
                .andExpect(jsonPath("$.exactMatch").value(true))
                .andExpect(jsonPath("$.zeroResults").value(false))
                .andExpect(jsonPath("$.results[0].published").doesNotExist())
                .andExpect(jsonPath("$.results[0].storageKey").doesNotExist())
                .andExpect(jsonPath("$.results[0]", not(hasKey("createdAt"))))
                .andExpect(jsonPath("$.page.page").value(0))
                .andExpect(jsonPath("$.page.size").value(6));
    }

    @Test
    void shouldMergeLocationAreaAndBudgetAcrossMessages() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-a",
                                  "message":"Busco un lote en Quimbaya",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ASK_NEXT"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.nextQuestion").value("¿Qué área tienes en mente?"))
                .andExpect(jsonPath("$.results").isEmpty())
                .andExpect(jsonPath("$.zeroResults").value(false));

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-a",
                                  "currentIntent":{"location":"quimbaya","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"unos 2000 metros",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ASK_NEXT"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.nextQuestion").value("¿Hasta qué presupuesto te gustaría llegar?"))
                .andExpect(jsonPath("$.zeroResults").value(false));

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-a",
                                  "currentIntent":{"location":"quimbaya","areaMin":1800,"areaMax":2200,"status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"160 millones máximo",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ASK_NEXT"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.intent.priceMax").value(160000000.00))
                .andExpect(jsonPath("$.nextQuestion").value("¿Tienes alguna preferencia por la topografía?"));
    }

    @Test
    void shouldUpdateBudgetWithoutLosingOtherCriteria() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-budget",
                                  "currentIntent":{"location":"quimbaya","areaMin":1800,"areaMax":2200,"priceMax":160000000,"topography":"plano","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"mejor hasta 180 millones",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.intent.topography").value("plano"))
                .andExpect(jsonPath("$.intent.priceMax").value(180000000.00));
    }

    @Test
    void shouldFilterByTopographyInContext() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-topography",
                                  "currentIntent":{"location":"quimbaya","areaMin":2200,"areaMax":2800,"priceMax":160000000,"status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"prefiero ondulado",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.intent.topography").value("ondulado"))
                .andExpect(jsonPath("$.results[0].lotCode").value("CEQ-02"));

    }

    @Test
    void shouldSearchAfterTopographyCompletesGuidedCriteria() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-ready",
                                  "currentIntent":{"location":"quimbaya","areaMin":1800,"areaMax":2200,"priceMax":160000000,"status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"plano",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.intent.priceMax").value(160000000.00))
                .andExpect(jsonPath("$.intent.topography").value("plano"))
                .andExpect(jsonPath("$.zeroResults").value(false));
    }

    @Test
    void shouldSearchDirectlyWithPartialCriteria() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"direct-search",
                                  "message":"Muéstrame lotes disponibles en Quimbaya",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.results[0].projectName").value("Endpoint Quimbaya"));
    }

    @Test
    void shouldSearchNowWithPartialContext() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"search-now",
                                  "currentIntent":{"location":"quimbaya","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"Buscar ahora",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"));
    }

    @Test
    void shouldClearTopographyAndSearchWithRemainingContext() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"clear-topography",
                                  "currentIntent":{"location":"quimbaya","areaMin":1800,"areaMax":2200,"priceMax":160000000,"topography":"plano","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"sin importar topografía",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.topography").doesNotExist())
                .andExpect(jsonPath("$.intent.topographyFlexible").value(true));
    }

    @Test
    void shouldKeepContextWhenSearchingCheaper() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"cheaper-refinement",
                                  "currentIntent":{"location":"quimbaya","areaMin":1800,"areaMax":2200,"priceMax":160000000,"topography":"plano","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"algo más barato",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SHOW_RESULTS"))
                .andExpect(jsonPath("$.intent.location").value("quimbaya"))
                .andExpect(jsonPath("$.intent.areaMin").value(1800.00))
                .andExpect(jsonPath("$.intent.topography").value("plano"))
                .andExpect(jsonPath("$.intent.priceMax").value(144000000.0000));
    }

    @Test
    void shouldStartNewSearchWithoutPreviousContext() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"reset-context",
                                  "currentIntent":{"location":"quimbaya","areaMin":1800,"areaMax":2200,"priceMax":160000000,"topography":"plano","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"Nueva búsqueda",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ASK_NEXT"))
                .andExpect(jsonPath("$.intent.location").doesNotExist())
                .andExpect(jsonPath("$.intent.areaMin").doesNotExist())
                .andExpect(jsonPath("$.intent.priceMax").doesNotExist())
                .andExpect(jsonPath("$.intent.topography").doesNotExist())
                .andExpect(jsonPath("$.nextQuestion").value("¿En qué zona te gustaría invertir?"));
    }

    @Test
    void shouldReturnHonestZeroResultsAndSearchActions() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"multi-turn-zero",
                                  "message":"lotes en Quimbaya de 2000 metros hasta 10 millones solo planos",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("SEARCH"))
                .andExpect(jsonPath("$.results").isEmpty())
                .andExpect(jsonPath("$.zeroResults").value(true))
                .andExpect(jsonPath("$.quickReplies").isArray());
    }

    @Test
    void shouldKeepContextIsolatedWhenFrontendSendsDifferentContext() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"same-browser-like-session",
                                  "currentIntent":{"location":"armenia","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"hasta 160 millones",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent.location").value("armenia"));

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId":"same-browser-like-session",
                                  "currentIntent":{"location":"quimbaya","status":"AVAILABLE","propertyType":"LOT"},
                                  "message":"hasta 160 millones",
                                  "page":0,
                                  "size":6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent.location").value("quimbaya"));
    }

    @Test
    void shouldRejectBlankMessage() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \",\"page\":0,\"size\":6}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectMessageLongerThanFiveHundredCharacters() throws Exception {
        String message = "a".repeat(501);

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + message + "\",\"page\":0,\"size\":6}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectSizeGreaterThanTwelve() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"lotes en Quimbaya\",\"page\":0,\"size\":13}"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldAllowPageTwentyRejectPageGreaterThanTwentyAndInvalidNestedIntentRange() throws Exception {
        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"lotes en Quimbaya","page":20,"size":6}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.page").value(20));

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"lotes en Quimbaya","page":21,"size":6}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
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
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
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
                            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                            .with(request -> { request.setRemoteAddr("10.40.0.10"); return request; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"sessionId":"%s","message":"lotes en Quimbaya","page":0,"size":1}
                                    """.formatted(sessionId)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/v1/public/concierge/messages")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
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
