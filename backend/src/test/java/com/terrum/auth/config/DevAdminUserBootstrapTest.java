package com.terrum.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class DevAdminUserBootstrapTest {

    private static final String ADMIN_EMAIL = "admin@terrum.local";
    private static final String RAW_PASSWORD = "LocalPassword123*";

    @Test
    void disabledBootstrapDoesNotCreateUser() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD
        );

        bootstrap.run(null);

        verifyNoInteractions(repository, passwordEncoder);
    }

    @Test
    void enabledBootstrapCreatesAdminTerrumUser() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.existsByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                ADMIN_EMAIL,
                RAW_PASSWORD
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());
        UserAccount savedUser = userCaptor.getValue();

        assertThat(savedUser.getFullName()).isEqualTo("Administrador Terrum");
        assertThat(savedUser.getEmail()).isEqualTo(ADMIN_EMAIL);
        assertThat(savedUser.getRole()).isEqualTo(UserRole.ADMIN_TERRUM);
        assertThat(savedUser.isEnabled()).isTrue();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();
    }

    @Test
    void enabledBootstrapNeverCreatesSuperAdmin() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.existsByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                ADMIN_EMAIL,
                RAW_PASSWORD
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());

        assertThat(userCaptor.getValue().getRole()).isNotEqualTo(UserRole.SUPER_ADMIN);
    }

    @Test
    void secondStartupDoesNotDuplicateExistingUser() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.existsByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(false, true);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                ADMIN_EMAIL,
                RAW_PASSWORD
        );

        bootstrap.run(null);
        bootstrap.run(null);

        verify(repository).save(any(UserAccount.class));
        verify(passwordEncoder).encode(RAW_PASSWORD);
    }

    @Test
    void passwordIsStoredHashedWithBCrypt() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        when(repository.existsByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(false);
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                ADMIN_EMAIL,
                RAW_PASSWORD
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());
        String passwordHash = userCaptor.getValue().getPasswordHash();

        assertThat(passwordHash).isNotEqualTo(RAW_PASSWORD);
        assertThat(passwordHash).startsWith("$2");
        assertThat(passwordEncoder.matches(RAW_PASSWORD, passwordHash)).isTrue();
    }

    @Test
    void productionProfileDoesNotActivateDevBootstrap() {
        new ApplicationContextRunner()
                .withUserConfiguration(DevBootstrapTestConfiguration.class)
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "terrum.dev-admin.bootstrap.enabled=true",
                        "terrum.dev-admin.bootstrap.email=" + ADMIN_EMAIL,
                        "terrum.dev-admin.bootstrap.password=" + RAW_PASSWORD
                )
                .run(context -> assertThat(context).doesNotHaveBean(DevAdminUserBootstrap.class));
    }

    @Test
    void existingUserDoesNotGetPasswordChangedSilently() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.existsByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(true);
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                ADMIN_EMAIL,
                RAW_PASSWORD
        );

        bootstrap.run(null);

        verify(repository, never()).save(any(UserAccount.class));
        verify(passwordEncoder, never()).encode(eq(RAW_PASSWORD));
    }

    @Configuration
    @Import(DevAdminUserBootstrap.class)
    static class DevBootstrapTestConfiguration {

        @Bean
        UserAccountRepository userAccountRepository() {
            return mock(UserAccountRepository.class);
        }

        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }
}
