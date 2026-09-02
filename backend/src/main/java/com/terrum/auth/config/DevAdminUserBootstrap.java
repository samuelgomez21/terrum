package com.terrum.auth.config;

import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevAdminUserBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevAdminUserBootstrap.class);
    private static final String ADMIN_FULL_NAME = "Administrador Terrum";

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final boolean resetExistingPassword;
    private final String adminEmail;
    private final String adminPassword;
    private final String superAdminEmail;

    public DevAdminUserBootstrap(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${terrum.dev-admin.bootstrap.enabled:false}") boolean enabled,
            @Value("${terrum.dev-admin.bootstrap.reset-existing-password:false}") boolean resetExistingPassword,
            @Value("${terrum.dev-admin.bootstrap.email:${TERRUM_DEV_SUPERADMIN_EMAIL:}}") String adminEmail,
            @Value("${terrum.dev-admin.bootstrap.password:${TERRUM_DEV_SUPERADMIN_PASSWORD:}}") String adminPassword,
            @Value("${terrum.dev-admin.bootstrap.super-admin-email:${TERRUM_DEV_SUPERADMIN_EMAIL:}}") String superAdminEmail
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.resetExistingPassword = resetExistingPassword;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.superAdminEmail = superAdminEmail;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        validateBootstrapConfiguration();

        userAccountRepository.findByEmailIgnoreCase(adminEmail).ifPresentOrElse(
                this::recoverExistingAdmin,
                this::createAdmin
        );
    }

    private void recoverExistingAdmin(UserAccount admin) {
        OffsetDateTime now = OffsetDateTime.now();
        boolean changed = false;

        if (!admin.isEnabled()) {
            admin.setEnabled(true);
            changed = true;
        }

        if (isTerrumSuperAdminBootstrap()) {
            if (admin.getRole() != UserRole.SUPER_ADMIN) {
                admin.setRole(UserRole.SUPER_ADMIN);
                changed = true;
            }
        } else if (admin.getRole() == UserRole.COMPRADOR) {
            admin.setRole(UserRole.ADMIN_TERRUM);
            changed = true;
        }

        boolean passwordChanged = false;
        if (resetExistingPassword && !passwordEncoder.matches(adminPassword, admin.getPasswordHash())) {
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.bumpTokenVersion(now);
            passwordChanged = true;
            log.warn("Bootstrap DEV recuperó el acceso administrativo para {}. Esta acción solo corre con perfil dev y debe desactivarse después de recuperar acceso.", maskEmail(adminEmail));
        }

        if (changed && !passwordChanged) {
            admin.markUpdated(now);
        }

        if (changed || passwordChanged) {
            userAccountRepository.save(admin);
        }
    }

    private void createAdmin() {
        OffsetDateTime now = OffsetDateTime.now();
        UserAccount admin = new UserAccount();
        admin.setFullName(ADMIN_FULL_NAME);
        admin.setEmail(adminEmail.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(isTerrumSuperAdminBootstrap() ? UserRole.SUPER_ADMIN : UserRole.ADMIN_TERRUM);
        admin.setEnabled(true);
        admin.markCreated(now);

        userAccountRepository.save(admin);
        log.info("Bootstrap DEV creó usuario administrativo {}.", maskEmail(adminEmail));
    }

    private boolean isTerrumSuperAdminBootstrap() {
        return superAdminEmail != null
                && !superAdminEmail.isBlank()
                && adminEmail != null
                && superAdminEmail.trim().equalsIgnoreCase(adminEmail.trim());
    }

    private void validateBootstrapConfiguration() {
        if (adminEmail == null || adminEmail.isBlank()) {
            throw new IllegalStateException("TERRUM_DEV_SUPERADMIN_EMAIL o DEV_ADMIN_EMAIL es obligatorio cuando el bootstrap local está habilitado.");
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException("TERRUM_DEV_SUPERADMIN_PASSWORD o DEV_ADMIN_PASSWORD es obligatorio cuando el bootstrap local está habilitado.");
        }

        if (adminPassword.length() < 10) {
            throw new IllegalStateException("La contraseña del bootstrap DEV debe tener mínimo 10 caracteres.");
        }
    }

    private String maskEmail(String email) {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        int atIndex = cleanEmail.indexOf('@');
        if (atIndex <= 1) {
            return "***";
        }
        return cleanEmail.charAt(0) + "***" + cleanEmail.substring(atIndex);
    }
}
