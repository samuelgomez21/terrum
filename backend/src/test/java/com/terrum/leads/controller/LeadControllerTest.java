package com.terrum.leads.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.auth.security.JwtService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class LeadControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JwtService jwtService;
    @Autowired UserAccountRepository userAccountRepository;

    @Test
    void shouldCreateLeadWithoutLoginAndIgnoreClientStatus() throws Exception {
        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Cliente P1C\",\"phone\":\"3001234567\",\"email\":\"cliente@example.com\",\"message\":\"Me interesa\",\"status\":\"DISCARDED\"}"))
                .andExpect(status().isCreated());

        String token = loginAndGetToken();
        mockMvc.perform(get("/api/v1/admin/leads").cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)).param("search", "Cliente P1C"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("NEW"));
    }

    @Test
    void shouldValidateLeadRequiredFields() throws Exception {
        mockMvc.perform(post("/api/v1/public/leads").contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"\",\"phone\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectAdminLeadsWithoutTokenAndAllowStatusChange() throws Exception {
        mockMvc.perform(get("/api/v1/admin/leads")).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/public/leads").contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"Lead Estado P1C\",\"phone\":\"3007654321\"}"))
                .andExpect(status().isCreated());
        String token = loginAndGetToken();
        String response = mockMvc.perform(get("/api/v1/admin/leads").cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)).param("search", "Lead Estado P1C").param("page", "0").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(1)).andReturn().getResponse().getContentAsString();
        Long leadId = objectMapper.readTree(response).get("content").get(0).get("id").asLong();

        mockMvc.perform(patch("/api/v1/admin/leads/{id}/status", leadId).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONTACTED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONTACTED"));
    }

    @Test
    void shouldCreateLeadWithValidProjectWithoutLot() throws Exception {
        String token = loginAndGetToken();
        Long projectId = createProject(token, "Lead Proyecto Valido P1C", "LPV-01").get("id").asLong();

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Proyecto Valido","phone":"3001112233","projectId":%d}
                                """.formatted(projectId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/admin/leads")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("search", "Lead Proyecto Valido"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].projectId").value(projectId))
                .andExpect(jsonPath("$.content[0].lotId").doesNotExist())
                .andExpect(jsonPath("$.content[0].status").value("NEW"));
    }

    @Test
    void shouldCreateLeadWithProjectAndLotFromSameProject() throws Exception {
        String token = loginAndGetToken();
        var project = createProject(token, "Lead Proyecto Lote Valido P1C", "LPL-01");
        Long projectId = project.get("id").asLong();
        Long lotId = project.get("lots").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Lote Valido","phone":"3002223344","projectId":%d,"lotId":%d,"status":"DISCARDED"}
                                """.formatted(projectId, lotId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/admin/leads")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("search", "Lead Lote Valido"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].projectId").value(projectId))
                .andExpect(jsonPath("$.content[0].lotId").value(lotId))
                .andExpect(jsonPath("$.content[0].status").value("NEW"));
    }

    @Test
    void shouldRejectLeadWhenProjectAndLotBelongToDifferentProjectsAndNotPersistIt() throws Exception {
        String token = loginAndGetToken();
        Long projectId = createProject(token, "Lead Proyecto Cruce P1C", "LPC-01").get("id").asLong();
        Long otherLotId = createProject(token, "Lead Otro Proyecto P1C", "LOP-01").get("lots").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Incoherente No Persistir","phone":"3003334455","projectId":%d,"lotId":%d}
                                """.formatted(projectId, otherLotId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/admin/leads")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("search", "Lead Incoherente No Persistir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldRejectLeadWithInvalidProjectIdOrLotId() throws Exception {
        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Lead Proyecto Inexistente\",\"phone\":\"3004445566\",\"projectId\":999999}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Lead Lote Inexistente\",\"phone\":\"3005556677\",\"lotId\":999999}"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldRejectUnpublishedProjectAndLotForPublicLead() throws Exception {
        String token = loginAndGetToken();
        var project = createProject(token, "Lead Proyecto No Publicado P1", "LNP-01", false);
        Long projectId = project.get("id").asLong();
        Long lotId = project.get("lots").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead No Publicado","phone":"3009001001","projectId":%d}
                                """.formatted(projectId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages[0]").value("Referencia publica no valida"));

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Lote No Publicado","phone":"3009001002","lotId":%d}
                                """.formatted(lotId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages[0]").value("Referencia publica no valida"));
    }

    @Test
    void shouldIgnoreClientControlledSourceAndPersistPublicLeadAsWeb() throws Exception {
        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .with(request -> { request.setRemoteAddr("10.30.0.11"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Intento Source Concierge","phone":"3009002001","source":"CONCIERGE"}
                                """))
                .andExpect(status().isCreated());

        String token = loginAndGetToken();
        mockMvc.perform(get("/api/v1/admin/leads")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .param("search", "Lead Intento Source Concierge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].source").value("WEB"));
    }

    @Test
    void shouldRateLimitPublicLeadsByNormalizedContact() throws Exception {
        String email = "Rate.Contact.P1@Test.com";
        for (int i = 0; i < 3; i++) {
            int index = i;
            mockMvc.perform(post("/api/v1/public/leads")
                            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                            .with(request -> { request.setRemoteAddr("10.30.1." + index); return request; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"fullName":"Lead Contact Rate","phone":"30090030%d","email":"%s"}
                                    """.formatted(i, email)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .with(request -> { request.setRemoteAddr("10.30.1.99"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Contact Rate Block","phone":"3009003099","email":"rate.contact.p1@test.com"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(org.springframework.http.HttpHeaders.RETRY_AFTER));
    }

    @Test
    void shouldRateLimitPublicLeadsByIp() throws Exception {
        String ip = "10.30.2.10";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/public/leads")
                            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                            .with(request -> { request.setRemoteAddr(ip); return request; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"fullName":"Lead Ip Rate %d","phone":"300901%04d"}
                                    """.formatted(i, i)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/v1/public/leads")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .with(request -> { request.setRemoteAddr(ip); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Lead Ip Rate Block","phone":"3009019999"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(org.springframework.http.HttpHeaders.RETRY_AFTER));
    }

    private String loginAndGetToken() {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        return jwtService.generateToken(new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPasswordHash(), user.isEnabled(), true, true, true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        ), user.getTokenVersion());
    }

    private com.fasterxml.jackson.databind.JsonNode createProject(String token, String name, String lotCode) throws Exception {
        return createProject(token, name, lotCode, true);
    }

    private com.fasterxml.jackson.databind.JsonNode createProject(String token, String name, String lotCode, boolean published) throws Exception {
        String response = mockMvc.perform(post("/api/v1/admin/projects")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","location":"Armenia, Quindio","description":"Proyecto para validar leads P1C.","status":"ACTIVE","startingPrice":100000000,"areaRange":"1000 m2 - 1500 m2","published":%s,"lots":[{"code":"%s","areaSquareMeters":1000,"price":100000000,"status":"AVAILABLE"}]}
                                """.formatted(name, published, lotCode)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response);
    }
}
