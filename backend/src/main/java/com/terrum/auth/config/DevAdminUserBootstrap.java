package com.terrum.auth.config;

import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import java.time.OffsetDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevAdminUserBootstrap implements ApplicationRunner {

    private static final String ADMIN_FULL_NAME = "Administrador Terrum";

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String adminEmail;
    private final String adminPassword;

    public DevAdminUserBootstrap(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${terrum.dev-admin.bootstrap.enabled:false}") boolean enabled,
            @Value("${terrum.dev-admin.bootstrap.email:admin@terrum.local}") String adminEmail,
            @Value("${terrum.dev-admin.bootstrap.password:}") String adminPassword
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        validateBootstrapConfiguration();

        if (userAccountRepository.existsByEmailIgnoreCase(adminEmail)) {
            return;
        }

        UserAccount admin = new UserAccount();
        admin.setFullName(ADMIN_FULL_NAME);
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(UserRole.ADMIN_TERRUM);
        admin.setEnabled(true);
        admin.markCreated(OffsetDateTime.now());

        userAccountRepository.save(admin);
    }

    private void validateBootstrapConfiguration() {
        if (adminEmail == null || adminEmail.isBlank()) {
            throw new IllegalStateException("DEV_ADMIN_EMAIL es obligatorio cuando el bootstrap local está habilitado.");
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException("DEV_ADMIN_PASSWORD es obligatorio cuando el bootstrap local está habilitado.");
        }
    }
}
