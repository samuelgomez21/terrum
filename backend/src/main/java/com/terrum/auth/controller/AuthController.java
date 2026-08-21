package com.terrum.auth.controller;

import com.terrum.auth.dto.LoginRequest;
import com.terrum.auth.dto.LoginResponse;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.auth.rate.LoginAttemptService;
import com.terrum.auth.rate.LoginRateLimitExceededException;
import com.terrum.auth.security.JwtService;
import com.terrum.users.dto.RegisterBuyerRequest;
import com.terrum.users.dto.UserSummaryResponse;
import com.terrum.users.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserAccountService userAccountService;
    private final LoginAttemptService loginAttemptService;
    private final ClientIpResolver clientIpResolver;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserAccountService userAccountService,
            LoginAttemptService loginAttemptService,
            ClientIpResolver clientIpResolver) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userAccountService = userAccountService;
        this.loginAttemptService = loginAttemptService;
        this.clientIpResolver = clientIpResolver;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String clientIp = clientIpResolver.resolve(httpRequest);
        LoginAttemptService.LoginAttemptDecision decision = loginAttemptService.consumeAttempt(request.email(), clientIp);
        if (!decision.allowed()) {
            throw new LoginRateLimitExceededException(decision.retryAfter());
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String token = jwtService.generateToken(userDetails);

            loginAttemptService.recordSuccess(request.email(), clientIp);
            log.info("Login exitoso ip={} usuario={}", clientIp, maskEmail(request.email()));

            String role = userDetails.getAuthorities().stream()
                    .findFirst()
                    .map(a -> a.getAuthority().replace("ROLE_", ""))
                    .orElse("");

            return new LoginResponse("Bearer", token, role);
        } catch (AuthenticationException exception) {
            throw exception;
        }
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserSummaryResponse registerBuyer(@Valid @RequestBody RegisterBuyerRequest request) {
        return userAccountService.registerBuyer(request);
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
