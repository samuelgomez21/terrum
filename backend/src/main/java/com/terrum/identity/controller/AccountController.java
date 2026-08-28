package com.terrum.identity.controller;

import com.terrum.auth.security.AdminSessionCookieProperties;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.identity.dto.AuthDtos.*;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/me")
public class AccountController {

    private final UserAccountService users;
    private final ClientIpResolver ip;
    private final AdminSessionCookieProperties adminSessionCookieProperties;

    public AccountController(
            UserAccountService users,
            ClientIpResolver ip,
            AdminSessionCookieProperties adminSessionCookieProperties) {
        this.users = users;
        this.ip = ip;
        this.adminSessionCookieProperties = adminSessionCookieProperties;
    }

    @GetMapping
    MeResponse me(Authentication auth, CsrfToken csrfToken, HttpServletResponse response) {
        String token = csrfToken.getToken();
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("XSRF-TOKEN", token)
                .httpOnly(false)
                .secure(adminSessionCookieProperties.isSecure())
                .path("/")
                .sameSite(adminSessionCookieProperties.getSameSite())
                .build()
                .toString());
        UserAccount u = users.findByEmail(auth.getName());
        return new MeResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.isEnabled());
    }

    @PostMapping("/password")
    GenericMessageResponse change(
            @Valid @RequestBody ChangePasswordRequest r,
            Authentication auth,
            HttpServletRequest req) {
        users.changePassword(auth.getName(), r.currentPassword(), r.newPassword(), r.confirmPassword(), ip.resolve(req));
        return new GenericMessageResponse("Contrasena actualizada correctamente.");
    }
}
