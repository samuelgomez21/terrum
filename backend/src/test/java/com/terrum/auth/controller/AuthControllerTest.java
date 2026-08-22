package com.terrum.auth.controller;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.users.dto.CreateUserRequest;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.users.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountService userAccountService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Test
    void shouldLoginAdminUser() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(request -> { request.setRemoteAddr("10.10.0.1"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"email\": \"superadmin@terrum.local\",\n  \"password\": \"SuperAdmin123*\"\n}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void shouldRejectInvalidLoginPayload() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"email\": \"correo-invalido\",\n  \"password\": \"\"\n}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validacion fallida"));
    }

    @Test
    void shouldRejectWrongCredentialsWithGenericMessage() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(request -> { request.setRemoteAddr("10.10.0.2"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"email\": \"superadmin@terrum.local\",\n  \"password\": \"WrongPassword123*\"\n}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales invalidas"))
                .andExpect(jsonPath("$.messages[0]").value("Correo o contrasena incorrectos"));
    }

    @Test
    void shouldRejectOldJwtAfterUserIsDisabled() throws Exception {
        String email = "admin.disabled.jwt@test.com";
        String password = "Password123*";
        userAccountService.createInternalUser(
                new CreateUserRequest("Admin Disabled Jwt", email, password, UserRole.ADMIN_TERRUM, true),
                UserRole.SUPER_ADMIN
        );

        String token = loginAndGetToken(email, password, "10.10.0.3");

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        UserAccount account = userAccountRepository.findByEmailIgnoreCase(email).orElseThrow();
        account.setEnabled(false);
        userAccountRepository.saveAndFlush(account);

        mockMvc.perform(post("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"fullName\": \"No debe crearse\",\n  \"email\": \"no.crear.jwt@test.com\",\n  \"password\": \"Password123*\",\n  \"role\": \"VENDEDOR\",\n  \"enabled\": true\n}"))
                .andExpect(status().isUnauthorized());

        org.junit.jupiter.api.Assertions.assertFalse(
                userAccountRepository.existsByEmailIgnoreCase("no.crear.jwt@test.com"),
                "La operacion protegida no debe ejecutarse con un JWT de usuario deshabilitado"
        );
    }


    @Test
    void shouldRejectDisabledUserLoginWithGenericUnauthorizedResponse() throws Exception {
        String email = "disabled.login@test.com";
        String password = "Password123*";
        userAccountService.createInternalUser(
                new CreateUserRequest("Disabled Login", email, password, UserRole.ADMIN_TERRUM, false),
                UserRole.SUPER_ADMIN
        );

        mockMvc.perform(loginRequest(email, password, "10.10.0.10"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales invalidas"))
                .andExpect(jsonPath("$.messages[0]").value("Correo o contrasena incorrectos"));
    }

    @Test
    void shouldAllowFirstFiveFailedAttemptsByEmailAndBlockTheSixth() throws Exception {
        String email = "rate.email@test.com";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(loginRequest(email, "BadPassword123*", "10.10.0.4"))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(loginRequest(email, "BadPassword123*", "10.10.0.4"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.error").value("Demasiados intentos"));
    }

    @Test
    void shouldBlockByIpEvenWithDifferentEmails() throws Exception {
        String ip = "10.10.0.5";
        for (int i = 0; i < 20; i++) {
            mockMvc.perform(loginRequest("rate-ip-" + i + "@test.com", "BadPassword123*", ip))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(loginRequest("rate-ip-over@test.com", "BadPassword123*", ip))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));
    }

    @Test
    void shouldNotEnumerateNonExistingUsers() throws Exception {
        mockMvc.perform(loginRequest("missing-user@test.com", "WrongPassword123*", "10.10.0.6"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales invalidas"))
                .andExpect(jsonPath("$.messages[0]").value("Correo o contrasena incorrectos"));
    }

    @Test
    void shouldResetEmailFailuresAfterSuccessfulLoginWithoutResettingIpLimit() throws Exception {
        String email = "rate.success@test.com";
        String password = "Password123*";
        String ip = "10.10.0.7";
        userAccountService.createInternalUser(
                new CreateUserRequest("Rate Success", email, password, UserRole.ADMIN_TERRUM, true),
                UserRole.SUPER_ADMIN
        );

        for (int i = 0; i < 4; i++) {
            mockMvc.perform(loginRequest(email, "BadPassword123*", ip))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(loginRequest(email, password, ip))
                .andExpect(status().isOk());

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(loginRequest(email, "BadPassword123*", ip))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(loginRequest(email, "BadPassword123*", ip))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void shouldIgnoreSpoofedForwardedForByDefault() throws Exception {
        String email = "spoofed-forwarded@test.com";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .with(request -> { request.setRemoteAddr("10.10.0.8"); return request; })
                            .header("X-Forwarded-For", "203.0.113." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, "BadPassword123*")))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(request -> { request.setRemoteAddr("10.10.0.8"); return request; })
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "BadPassword123*")))
                .andExpect(status().isTooManyRequests());
    }


    @Test
    void shouldNotExposePublicBuyerRegisterEndpoint() throws Exception {
        String email = "public.register.disabled@test.com";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Public Register Disabled","email":"%s","password":"Password123*"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized());

        org.junit.jupiter.api.Assertions.assertFalse(
                userAccountRepository.existsByEmailIgnoreCase(email),
                "El endpoint publico /auth/register no debe crear compradores"
        );
    }

    @Test
    void shouldRejectMissingTokenAsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("No autenticado"));
    }

    @Test
    void shouldRejectForbiddenAccessWithoutClearingAuthenticationSemantics() throws Exception {
        String email = "buyer.forbidden@test.com";
        String password = "Password123*";
        userAccountService.registerBuyer(new com.terrum.users.dto.RegisterBuyerRequest("Buyer Forbidden", email, password));

        String token = loginAndGetToken(email, password, "10.10.0.9");

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Acceso denegado"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder loginRequest(
            String email,
            String password,
            String ip) {
        return post("/api/v1/auth/login")
                .with(request -> { request.setRemoteAddr(ip); return request; })
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(email, password));
    }

    private String loginAndGetToken(String email, String password, String ip) throws Exception {
        MvcResult result = mockMvc.perform(loginRequest(email, password, ip))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not("")))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
