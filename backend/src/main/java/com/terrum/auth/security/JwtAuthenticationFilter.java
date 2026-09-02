package com.terrum.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.shared.error.ApiErrorResponse;
import com.terrum.users.repository.UserAccountRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TerrumUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;
    private final UserAccountRepository userAccountRepository;
    private final AdminSessionCookieService adminSessionCookieService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            TerrumUserDetailsService userDetailsService,
            ObjectMapper objectMapper,
            UserAccountRepository userAccountRepository,
            AdminSessionCookieService adminSessionCookieService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.objectMapper = objectMapper;
        this.userAccountRepository = userAccountRepository;
        this.adminSessionCookieService = adminSessionCookieService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String token = extractSessionCookie(request);
        if (token == null || token.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        String username;

        try {
            username = jwtService.extractUsername(token);
        } catch (JwtException | IllegalArgumentException exception) {
            rejectUnauthorized(response);
            return;
        }

        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails;
            try {
                userDetails = userDetailsService.loadUserByUsername(username);
            } catch (UsernameNotFoundException exception) {
                rejectUnauthorized(response);
                return;
            }

            if (!userDetails.isEnabled() || userDetails.getAuthorities().isEmpty()) {
                rejectUnauthorized(response);
                return;
            }

            int tokenVersion = userAccountRepository.findByEmailIgnoreCase(username)
                    .map(com.terrum.users.entity.UserAccount::getTokenVersion)
                    .orElse(-1);

            if (jwtService.isTokenValid(token, userDetails, tokenVersion)) {
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractSessionCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (adminSessionCookieService.cookieName().equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void rejectUnauthorized(HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                Instant.now(),
                HttpServletResponse.SC_UNAUTHORIZED,
                "No autenticado",
                List.of("Token invalido o expirado")
        ));
    }
}
