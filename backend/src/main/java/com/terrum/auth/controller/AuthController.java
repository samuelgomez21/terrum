package com.terrum.auth.controller;

import com.terrum.auth.dto.LoginRequest;
import com.terrum.auth.dto.LoginResponse;
import com.terrum.auth.security.JwtService;
import com.terrum.users.dto.RegisterBuyerRequest;
import com.terrum.users.dto.UserSummaryResponse;
import com.terrum.users.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserAccountService userAccountService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService, UserAccountService userAccountService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userAccountService = userAccountService;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(userDetails);

        String role = userDetails.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElse("");

        return new LoginResponse("Bearer", token, role);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserSummaryResponse registerBuyer(@Valid @RequestBody RegisterBuyerRequest request) {
        return userAccountService.registerBuyer(request);
    }
}
