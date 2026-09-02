package com.terrum.auth.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.auth.security.AdminSessionCookieProperties;
import com.terrum.auth.security.JwtService;
import com.terrum.identity.entity.PasswordResetToken;
import com.terrum.identity.entity.TwoFactorChallenge;
import com.terrum.identity.repository.PasswordResetTokenRepository;
import com.terrum.identity.repository.TwoFactorChallengeRepository;
import com.terrum.identity.service.SecretTokenService;
import com.terrum.users.dto.CreateUserRequest;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.users.service.UserAccountService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockHttpSession;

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

    @Autowired
    private JwtService jwtService;

    @Autowired
    private TwoFactorChallengeRepository twoFactorChallengeRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private SecretTokenService secretTokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${terrum.security.jwt-secret}")
    private String jwtSecret;

    @Test
    void shouldLoginAdminUserWithChallengeOnly() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .with(request -> { request.setRemoteAddr("10.10.0.1"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"email\": \"superadmin@terrum.local\",\n  \"password\": \"SuperAdmin123*\"\n}"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(jsonPath("$.requiresTwoFactor").value(true))
                .andExpect(jsonPath("$.challengeId").isNotEmpty())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.tokenType").doesNotExist());
    }

    @Test
    void shouldRejectInvalidLoginPayload() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"email\": \"correo-invalido\",\n  \"password\": \"\"\n}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validacion fallida"));
    }

    @Test
    void shouldRejectWrongCredentialsWithGenericMessage() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .with(request -> { request.setRemoteAddr("10.10.0.2"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\n  \"email\": \"superadmin@terrum.local\",\n  \"password\": \"WrongPassword123*\"\n}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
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
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk());

        UserAccount account = userAccountRepository.findByEmailIgnoreCase(email).orElseThrow();
        account.setEnabled(false);
        userAccountRepository.saveAndFlush(account);

        mockMvc.perform(post("/api/v1/admin/users")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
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
                            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                            .with(request -> { request.setRemoteAddr("10.10.0.8"); return request; })
                            .header("X-Forwarded-For", "203.0.113." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, "BadPassword123*")))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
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
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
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
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Acceso denegado"));
    }

    @Test
    void shouldSetHttpOnlyCookieAndHideJwtBodyAfterValidTwoFactor() throws Exception {
        TwoFactorChallenge challenge = createTwoFactorChallenge("superadmin@terrum.local", "123456", OffsetDateTime.now().plusMinutes(5), 0, null);

        mockMvc.perform(post("/api/v1/auth/2fa/verify")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challenge.getPublicId() + "\",\"code\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("terrum_admin_session=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, not(containsString("Secure"))))
                .andExpect(jsonPath("$.requiresTwoFactor").value(false))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.tokenType").doesNotExist());
    }

    @Test
    void shouldKeepProductionAdminSessionCookieSecureByDefault() {
        AdminSessionCookieProperties properties = new AdminSessionCookieProperties();

        assertTrue(properties.isSecure());
        org.junit.jupiter.api.Assertions.assertEquals("terrum_admin_session", properties.getName());
        org.junit.jupiter.api.Assertions.assertEquals("Strict", properties.getSameSite());
        org.junit.jupiter.api.Assertions.assertEquals("/api/v1/", properties.getPath());
    }

    @Test
    void shouldNotSetCookieForInvalidTwoFactor() throws Exception {
        TwoFactorChallenge challenge = createTwoFactorChallenge("superadmin@terrum.local", "123456", OffsetDateTime.now().plusMinutes(5), 0, null);

        mockMvc.perform(post("/api/v1/auth/2fa/verify")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challenge.getPublicId() + "\",\"code\":\"000000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void shouldRejectExpiredTwoFactorWithoutSettingSessionCookie() throws Exception {
        TwoFactorChallenge challenge = createTwoFactorChallenge("superadmin@terrum.local", "123456", OffsetDateTime.now().minusMinutes(1), 0, null);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/2fa/verify")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challenge.getPublicId() + "\",\"code\":\"123456\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertNoAdminSessionCookie(result);
    }

    @Test
    void shouldRejectConsumedTwoFactorWithoutSettingSessionCookie() throws Exception {
        TwoFactorChallenge challenge = createTwoFactorChallenge("superadmin@terrum.local", "123456", OffsetDateTime.now().plusMinutes(5), 0, OffsetDateTime.now().minusSeconds(10));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/2fa/verify")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challenge.getPublicId() + "\",\"code\":\"123456\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertNoAdminSessionCookie(result);
    }

    @Test
    void shouldRejectTwoFactorAfterMaxAttemptsWithoutSettingSessionCookie() throws Exception {
        TwoFactorChallenge challenge = createTwoFactorChallenge("superadmin@terrum.local", "123456", OffsetDateTime.now().plusMinutes(5), 5, null);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/2fa/verify")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challenge.getPublicId() + "\",\"code\":\"123456\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertNoAdminSessionCookie(result);
    }

    @Test
    void shouldRejectValidBearerWithoutSessionCookie() throws Exception {
        String token = loginAndGetToken("superadmin@terrum.local", "SuperAdmin123*", "10.10.0.11");

        mockMvc.perform(get("/api/v1/admin/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectExpiredSessionCookieThroughJwtFilter() throws Exception {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        String expiredToken = generateExpiredToken(user);

        mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new Cookie("terrum_admin_session", expiredToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("No autenticado"));
    }

    @Test
    void shouldAuthenticateAdminMeWithSessionCookieAndBootstrapCsrf() throws Exception {
        String token = loginAndGetToken("superadmin@terrum.local", "SuperAdmin123*", "10.10.0.13");

        mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("XSRF-TOKEN=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, not(containsString("Secure"))))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, not(containsString("HttpOnly"))));
    }

    @Test
    void shouldUseBootstrappedCsrfTokenForRealAdminMutation() throws Exception {
        String token = loginAndGetToken("superadmin@terrum.local", "SuperAdmin123*", "10.10.0.17");
        MvcResult bootstrap = bootstrapCsrf(token);
        String xsrfToken = extractCookieValue(bootstrap, "XSRF-TOKEN");

        mockMvc.perform(post("/api/v1/admin/users")
                        .session((MockHttpSession) bootstrap.getRequest().getSession(false))
                        .cookie(new Cookie("terrum_admin_session", token), new Cookie("XSRF-TOKEN", xsrfToken))
                        .header("X-XSRF-TOKEN", xsrfToken)
                        .header("X-CSRF-TOKEN", xsrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Csrf Bootstrap User","email":"csrf.bootstrap.user@test.com","password":"Password123*","role":"VENDEDOR","enabled":true}
                                """))
                .andExpect(status().isCreated());

        assertTrue(userAccountRepository.existsByEmailIgnoreCase("csrf.bootstrap.user@test.com"));
    }

    @Test
    void shouldRejectOldSessionAfterPasswordChangeAndNotIssueReplacementSession() throws Exception {
        String email = "password.change.session@test.com";
        String currentPassword = "Password123*";
        userAccountService.createInternalUser(
                new CreateUserRequest("Password Change Session", email, currentPassword, UserRole.ADMIN_TERRUM, true),
                UserRole.SUPER_ADMIN
        );
        String token = loginAndGetToken(email, currentPassword, "10.10.0.18");
        MvcResult bootstrap = bootstrapCsrf(token);
        String xsrfToken = extractCookieValue(bootstrap, "XSRF-TOKEN");

        MvcResult passwordChange = mockMvc.perform(post("/api/v1/admin/me/password")
                        .session((MockHttpSession) bootstrap.getRequest().getSession(false))
                        .cookie(new Cookie("terrum_admin_session", token), new Cookie("XSRF-TOKEN", xsrfToken))
                        .header("X-XSRF-TOKEN", xsrfToken)
                        .header("X-CSRF-TOKEN", xsrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"Password123*","newPassword":"NewPassword123*","confirmPassword":"NewPassword123*"}
                                """))
                .andExpect(status().isOk())
                .andReturn();

        assertNoAdminSessionCookie(passwordChange);
        mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new Cookie("terrum_admin_session", token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectOldSessionAfterPasswordReset() throws Exception {
        String email = "password.reset.session@test.com";
        String rawResetToken = "known-reset-token-for-session-test";
        userAccountService.createInternalUser(
                new CreateUserRequest("Password Reset Session", email, "Password123*", UserRole.ADMIN_TERRUM, true),
                UserRole.SUPER_ADMIN
        );
        String sessionToken = loginAndGetToken(email, "Password123*", "10.10.0.19");
        createPasswordResetToken(email, rawResetToken, OffsetDateTime.now().plusMinutes(30), null);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","newPassword":"ResetPassword123*","confirmPassword":"ResetPassword123*"}
                                """.formatted(rawResetToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new Cookie("terrum_admin_session", sessionToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectTamperedSessionCookie() throws Exception {
        mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", "tampered.jwt.value")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectSessionCookieAfterTokenVersionMismatch() throws Exception {
        String token = loginAndGetToken("superadmin@terrum.local", "SuperAdmin123*", "10.10.0.14");
        UserAccount account = userAccountRepository.findByEmailIgnoreCase("superadmin@terrum.local").orElseThrow();
        account.bumpTokenVersion(OffsetDateTime.now());
        userAccountRepository.saveAndFlush(account);

        mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRequireCsrfForAdminMutationWhenSessionCookieExists() throws Exception {
        String token = loginAndGetToken("superadmin@terrum.local", "SuperAdmin123*", "10.10.0.15");

        mockMvc.perform(post("/api/v1/admin/users")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Csrf Required","email":"csrf.required@test.com","password":"Password123*","role":"VENDEDOR","enabled":true}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldLogoutOnlyWithSessionCookieAndCsrf() throws Exception {
        String token = loginAndGetToken("superadmin@terrum.local", "SuperAdmin123*", "10.10.0.16");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .cookie(new jakarta.servlet.http.Cookie("terrum_admin_session", token)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("terrum_admin_session=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/")));
    }

    private MvcResult bootstrapCsrf(String sessionToken) throws Exception {
        return mockMvc.perform(get("/api/v1/admin/me")
                        .cookie(new Cookie("terrum_admin_session", sessionToken)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("XSRF-TOKEN=")))
                .andReturn();
    }

    private String extractCookieValue(MvcResult result, String cookieName) {
        return result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(cookie -> cookie.startsWith(cookieName + "="))
                .map(cookie -> cookie.substring((cookieName + "=").length(), cookie.indexOf(';')))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontro Set-Cookie para " + cookieName));
    }

    private void assertNoAdminSessionCookie(MvcResult result) {
        boolean hasSessionCookie = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .anyMatch(cookie -> cookie.startsWith("terrum_admin_session="));
        assertFalse(hasSessionCookie, "La respuesta no debe emitir terrum_admin_session");
    }

    private String generateExpiredToken(UserAccount user) {
        Instant issuedAt = Instant.now().minus(2, ChronoUnit.HOURS);
        Instant expiredAt = Instant.now().minus(1, ChronoUnit.HOURS);
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("tokenVersion", user.getTokenVersion())
                .claim("authorities", List.of("ROLE_" + user.getRole().name()))
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiredAt))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private void createPasswordResetToken(String email, String rawToken, OffsetDateTime expiresAt, OffsetDateTime consumedAt) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email).orElseThrow();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(secretTokenService.sha256(rawToken));
        token.setCreatedAt(OffsetDateTime.now());
        token.setExpiresAt(expiresAt);
        token.setConsumedAt(consumedAt);
        token.setRequestedIp("10.10.0.20");
        passwordResetTokenRepository.saveAndFlush(token);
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

    private String loginAndGetToken(String email, String password, String ip) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email).orElseThrow();
        return jwtService.generateToken(new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPasswordHash(), user.isEnabled(), true, true, true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        ), user.getTokenVersion());
    }

    private TwoFactorChallenge createTwoFactorChallenge(String email, String code, OffsetDateTime expiresAt, int attempts, OffsetDateTime consumedAt) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email).orElseThrow();
        TwoFactorChallenge challenge = new TwoFactorChallenge();
        challenge.setPublicId(java.util.UUID.randomUUID());
        challenge.setUser(user);
        challenge.setCodeHash(passwordEncoder.encode(code));
        challenge.setAttempts(attempts);
        challenge.setMaxAttempts(5);
        challenge.setCreatedAt(OffsetDateTime.now());
        challenge.setLastSentAt(OffsetDateTime.now());
        challenge.setExpiresAt(expiresAt);
        challenge.setConsumedAt(consumedAt);
        challenge.setClientIp("10.10.0.12");
        return twoFactorChallengeRepository.saveAndFlush(challenge);
    }

    private String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
