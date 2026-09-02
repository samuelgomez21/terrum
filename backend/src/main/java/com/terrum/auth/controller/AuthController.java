package com.terrum.auth.controller;

import com.terrum.auth.dto.LoginRequest;
import com.terrum.auth.dto.LoginResponse;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.auth.rate.LoginAttemptService;
import com.terrum.auth.rate.LoginRateLimitExceededException;
import com.terrum.identity.dto.AuthDtos.*;
import com.terrum.identity.service.IdentityAuthService;
import com.terrum.auth.security.AdminSessionCookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpHeaders;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final IdentityAuthService identityAuthService;
    private final LoginAttemptService loginAttemptService;
    private final ClientIpResolver clientIpResolver;
    private final AdminSessionCookieService adminSessionCookieService;

    public AuthController(
            AuthenticationManager authenticationManager,
            IdentityAuthService identityAuthService,
            LoginAttemptService loginAttemptService,
            ClientIpResolver clientIpResolver,
            AdminSessionCookieService adminSessionCookieService) {
        this.authenticationManager = authenticationManager;
        this.identityAuthService = identityAuthService;
        this.loginAttemptService = loginAttemptService;
        this.clientIpResolver = clientIpResolver;
        this.adminSessionCookieService = adminSessionCookieService;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String clientIp = clientIpResolver.resolve(httpRequest);
        LoginAttemptService.LoginAttemptDecision decision = loginAttemptService.consumeAttempt(request.email(), clientIp);
        if (!decision.allowed()) {
            throw new LoginRateLimitExceededException(decision.retryAfter());
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
            loginAttemptService.recordSuccess(request.email(), clientIp);
            log.info("Password correcto, 2FA requerido ip={} usuario={}", clientIp, maskEmail(request.email()));
            return identityAuthService.createTwoFactorChallenge(request.email(), clientIp);
        } catch (AuthenticationException exception) {
            throw exception;
        }
    }

    @PostMapping("/2fa/verify")
    LoginResponse verifyTwoFactor(@Valid @RequestBody TwoFactorVerifyRequest request, HttpServletRequest httpRequest, HttpServletResponse response) {
        String jwt = identityAuthService.verifyTwoFactor(request.challengeId(), request.code(), clientIpResolver.resolve(httpRequest));
        response.addHeader(HttpHeaders.SET_COOKIE, adminSessionCookieService.createSessionCookie(jwt).toString());
        return LoginResponse.authenticated();
    }

    @PostMapping("/logout")
    GenericMessageResponse logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, adminSessionCookieService.clearSessionCookie().toString());
        return new GenericMessageResponse("Sesion cerrada correctamente.");
    }

    @PostMapping("/2fa/resend")
    GenericMessageResponse resendTwoFactor(@Valid @RequestBody TwoFactorResendRequest request, HttpServletRequest httpRequest) {
        identityAuthService.resendTwoFactor(request.challengeId(), clientIpResolver.resolve(httpRequest));
        return new GenericMessageResponse("Si el desafio sigue vigente, enviamos un nuevo codigo.");
    }

    @PostMapping("/forgot-password")
    GenericMessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request, HttpServletRequest httpRequest) {
        identityAuthService.requestPasswordReset(request.email(), clientIpResolver.resolve(httpRequest));
        return new GenericMessageResponse("Si el correo existe, enviaremos instrucciones para recuperar la cuenta.");
    }

    @PostMapping("/reset-password")
    GenericMessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request, HttpServletRequest httpRequest) {
        identityAuthService.resetPassword(request.token(), request.newPassword(), request.confirmPassword(), clientIpResolver.resolve(httpRequest));
        return new GenericMessageResponse("Contrasena actualizada correctamente.");
    }

    private String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "***";
        }
        String cleanEmail = email.trim().toLowerCase();
        int atIndex = cleanEmail.indexOf('@');
        if (atIndex <= 1) {
            return "***";
        }
        return cleanEmail.charAt(0) + "***" + cleanEmail.substring(atIndex);
    }
}
