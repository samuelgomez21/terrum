package com.terrum.users.controller;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terrum.users.dto.CreateUserRequest;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.users.service.UserAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountService userAccountService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @BeforeEach
    void setUp() {
        // Limpiar usuarios creados en cada test (excepto el superadmin seeder que ya existe)
        // @Transactional rollback se encarga de la limpieza automática
    }

    // ── Acceso sin autenticación ──────────────────────────────────────────────

    @Test
    void shouldRejectAccessWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    // ── Invariante: solo SUPER_ADMIN puede crear SUPER_ADMIN ─────────────────

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminCreatingSuperAdmin() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "Nuevo Superadmin", "nuevo.super@test.com", "Password123*", UserRole.SUPER_ADMIN, true
        );
        mockMvc.perform(post("/api/v1/admin/users")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADMIN_TERRUM")
    void shouldRejectAdminTerrumCreatingSuperAdmin() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "Escalada", "escalada@test.com", "Password123*", UserRole.SUPER_ADMIN, true
        );
        mockMvc.perform(post("/api/v1/admin/users")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectNullActorRoleCreatingSuperAdmin() {
        CreateUserRequest request = new CreateUserRequest(
                "Escalada Sin Rol", "escalada.null@test.com", "Password123*", UserRole.SUPER_ADMIN, true
        );

        assertThrows(AccessDeniedException.class, () -> userAccountService.createInternalUser(request, null));
    }

    @Test
    @WithMockUser(username = "vendedor@test.com", roles = "VENDEDOR")
    void shouldRejectVendedorCreatingSuperAdmin() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "Escalada Vendedor", "escv@test.com", "Password123*", UserRole.SUPER_ADMIN, true
        );
        mockMvc.perform(post("/api/v1/admin/users")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN_TERRUM")
    void shouldAllowAdminTerrumCreatingVendedor() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "Vendedor Valido", "vv_unique@test.com", "Password123*", UserRole.VENDEDOR, true
        );
        mockMvc.perform(post("/api/v1/admin/users")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    // ── Listado: ADMIN_TERRUM no puede filtrar por rol SUPER_ADMIN ────────────

    @Test
    @WithMockUser(roles = "ADMIN_TERRUM")
    void shouldRejectAdminTerrumFetchingByRoleSuperAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users?role=SUPER_ADMIN"))
                .andExpect(status().isForbidden());
    }

    // ── Listado general: respuesta excluye cuentas SUPER_ADMIN ───────────────

    @Test
    @WithMockUser(roles = "ADMIN_TERRUM")
    void shouldNotIncludeSuperAdminInGeneralListForAdminTerrum() throws Exception {
        // Crear un vendedor visible para ADMIN_TERRUM
        userAccountService.createInternalUser(
                new CreateUserRequest("Vendedor Lista", "vlist@test.com", "Password123*", UserRole.VENDEDOR, true),
                UserRole.SUPER_ADMIN
        );

        // El seeder ya garantiza que existe al menos un SUPER_ADMIN en el perfil test
        // Verificar que el SUPER_ADMIN del seeder existe
        boolean hasSuperAdmin = userAccountRepository.findAll().stream()
                .anyMatch(u -> u.getRole() == UserRole.SUPER_ADMIN);
        org.junit.jupiter.api.Assertions.assertTrue(hasSuperAdmin, "Debe existir al menos un SUPER_ADMIN en el sistema");

        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isOk())
                // La lista debe tener al menos el vendedor creado
                .andExpect(jsonPath("$.content", not(empty())))
                // Ningún elemento de la lista debe tener role == SUPER_ADMIN
                .andExpect(jsonPath("$.content[?(@.role == 'SUPER_ADMIN')]", hasSize(0)));
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldRejectAdminUsersPageOutsideAllowedRangeWithoutClamping() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                        .param("page", "1000")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1000));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("page", "1001")
                        .param("size", "10"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("page", "-1")
                        .param("size", "10"))
                .andExpect(status().isBadRequest());
    }

}
