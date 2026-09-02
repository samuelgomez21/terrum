package com.terrum.shared.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.auth.security.AdminSessionCookieService;
import com.terrum.auth.security.CsrfCookieMaterializationFilter;
import com.terrum.auth.security.JwtAuthenticationFilter;
import com.terrum.shared.error.ApiErrorResponse;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "base-uri 'self'",
            "object-src 'none'",
            "frame-ancestors 'none'",
            "form-action 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline'",
            "img-src 'self'",
            "font-src 'self'",
            "connect-src 'self'"
    );

    private static final String PERMISSIONS_POLICY = String.join(", ",
            "camera=()",
            "microphone=()",
            "geolocation=()",
            "payment=()",
            "usb=()",
            "fullscreen=(self)",
            "clipboard-read=()",
            "clipboard-write=()"
    );

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final List<String> allowedOrigins;
    private final boolean swaggerEnabled;
    private final ObjectMapper objectMapper;
    private final AdminSessionCookieService adminSessionCookieService;
    private final CsrfCookieMaterializationFilter csrfCookieMaterializationFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            @Value("${terrum.security.allowed-origins:http://localhost}") String allowedOriginsStr,
            @Value("${springdoc.api-docs.enabled:true}") boolean swaggerEnabled,
            ObjectMapper objectMapper,
            AdminSessionCookieService adminSessionCookieService,
            CsrfCookieMaterializationFilter csrfCookieMaterializationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.allowedOrigins = Arrays.asList(allowedOriginsStr.split(","));
        this.swaggerEnabled = swaggerEnabled;
        this.objectMapper = objectMapper;
        this.adminSessionCookieService = adminSessionCookieService;
        this.csrfCookieMaterializationFilter = csrfCookieMaterializationFilter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .requireCsrfProtectionMatcher(request -> {
                            String method = request.getMethod();
                            boolean mutating = "POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method);
                            return mutating && hasAdminSessionCookie(request.getCookies());
                        })
                        .ignoringRequestMatchers(
                                "/api/v1/auth/login",
                                "/api/v1/auth/2fa/verify",
                                "/api/v1/auth/2fa/resend",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password",
                                "/api/v1/auth/invitations/accept",
                                "/api/v1/public/**"
                        ))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frameOptions -> frameOptions.deny())
                        .referrerPolicy(referrerPolicy -> referrerPolicy.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .permissionsPolicyHeader(permissionsPolicy -> permissionsPolicy.policy(PERMISSIONS_POLICY))
                        .contentSecurityPolicy(contentSecurityPolicy -> contentSecurityPolicy.policyDirectives(CONTENT_SECURITY_POLICY))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .maxAgeInSeconds(31536000)
                                .includeSubDomains(false)
                                .preload(false)))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> writeError(
                                response,
                                401,
                                "No autenticado",
                                List.of("Token ausente, invalido o expirado")
                        ))
                        .accessDeniedHandler((request, response, exception) -> writeError(
                                response,
                                403,
                                "Acceso denegado",
                                List.of("No tienes permisos para realizar esta accion")
                        ))
                )
                .authorizeHttpRequests(auth -> {
                    var registry = auth
                            .requestMatchers(
                                     "/api/v1/health",
                                     "/api/v1/auth/login",
                                     "/api/v1/auth/2fa/verify",
                                     "/api/v1/auth/2fa/resend",
                                     "/api/v1/auth/forgot-password",
                                     "/api/v1/auth/reset-password",
                                     "/api/v1/auth/invitations/accept",
                                     "/api/v1/public/**",
                                     "/actuator/health"
                            ).permitAll();

                    if (swaggerEnabled) {
                        registry.requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll();
                    }

                    registry.requestMatchers(HttpMethod.DELETE, "/api/v1/admin/projects/*").hasRole("SUPER_ADMIN")
                            .requestMatchers("/api/v1/admin/**").hasAnyRole("SUPER_ADMIN", "ADMIN_TERRUM")
                            .anyRequest().authenticated();
                })
                .addFilterAfter(csrfCookieMaterializationFilter, CsrfFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins.stream().map(String::trim).filter(origin -> !origin.isBlank() && !"*".equals(origin)).toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private void writeError(
            jakarta.servlet.http.HttpServletResponse response,
            int status,
            String error,
            List<String> messages) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                Instant.now(),
                status,
                error,
                messages
        ));
    }

    private boolean hasAdminSessionCookie(Cookie[] cookies) {
        if (cookies == null) {
            return false;
        }
        for (Cookie cookie : cookies) {
            if (adminSessionCookieService.cookieName().equals(cookie.getName())) {
                return true;
            }
        }
        return false;
    }
}
