package com.terrum.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.terrum.identity.repository.UserInvitationRepository;
import com.terrum.identity.service.IdentityAuthService;
import com.terrum.identity.service.SecretTokenService;
import com.terrum.identity.service.SecurityAuditService;
import com.terrum.mail.TerrumMailService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import com.terrum.users.service.UserAccountService;
import java.time.OffsetDateTime;
import java.util.Optional;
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
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
        );

        bootstrap.run(null);

        verifyNoInteractions(repository, passwordEncoder);
    }

    @Test
    void enabledBootstrapCreatesAdminTerrumUser() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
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
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());

        assertThat(userCaptor.getValue().getRole()).isNotEqualTo(UserRole.SUPER_ADMIN);
    }

    @Test
    void enabledBootstrapCreatesSuperAdminWhenExplicitlyConfigured() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                ADMIN_EMAIL
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getRole()).isEqualTo(UserRole.SUPER_ADMIN);
        assertThat(userCaptor.getValue().isEnabled()).isTrue();
    }

    @Test
    void existingConfiguredOwnerIsPromotedToSuperAdminWithoutPasswordReset() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        UserAccount existingUser = adminUser();
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.of(existingUser));
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                ADMIN_EMAIL
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getRole()).isEqualTo(UserRole.SUPER_ADMIN);
        verify(passwordEncoder, never()).encode(eq(RAW_PASSWORD));
        verify(passwordEncoder, never()).matches(eq(RAW_PASSWORD), any());
    }

    @Test
    void secondStartupDoesNotDuplicateExistingUser() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        UserAccount existingUser = adminUser();
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty(), Optional.of(existingUser));
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("hashed-password");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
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
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.empty());
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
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
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.of(adminUser()));
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
        );

        bootstrap.run(null);

        verify(repository, never()).save(any(UserAccount.class));
        verify(passwordEncoder, never()).encode(eq(RAW_PASSWORD));
    }

    @Test
    void existingUserPasswordCanBeResetExplicitlyInDev() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        UserAccount existingUser = adminUser();
        existingUser.setPasswordHash("old-hash");
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches(RAW_PASSWORD, "old-hash")).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn("new-hash");
        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                true,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
        );

        bootstrap.run(null);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("new-hash");
        assertThat(userCaptor.getValue().getTokenVersion()).isEqualTo(1);
        assertThat(userCaptor.getValue().isEnabled()).isTrue();
    }

    @Test
    void changedPasswordSurvivesBootstrapRestartWhenResetIsFalse() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        String changedPassword = "ChangedPassword123*";
        UserAccount existingUser = adminUser();
        existingUser.setPasswordHash(passwordEncoder.encode(RAW_PASSWORD));
        when(repository.findByEmailIgnoreCase(ADMIN_EMAIL)).thenReturn(Optional.of(existingUser));
        UserAccountService userAccountService = new UserAccountService(
                repository,
                passwordEncoder,
                mock(UserInvitationRepository.class),
                mock(SecretTokenService.class),
                mock(TerrumMailService.class),
                mock(SecurityAuditService.class),
                mock(IdentityAuthService.class)
        );

        userAccountService.changePassword(ADMIN_EMAIL, RAW_PASSWORD, changedPassword, changedPassword, "127.0.0.1");

        DevAdminUserBootstrap bootstrap = new DevAdminUserBootstrap(
                repository,
                passwordEncoder,
                true,
                false,
                ADMIN_EMAIL,
                RAW_PASSWORD,
                null
        );
        bootstrap.run(null);

        assertThat(passwordEncoder.matches(changedPassword, existingUser.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches(RAW_PASSWORD, existingUser.getPasswordHash())).isFalse();
    }

    private UserAccount adminUser() {
        UserAccount user = new UserAccount();
        user.setFullName("Administrador Terrum");
        user.setEmail(ADMIN_EMAIL);
        user.setPasswordHash("hashed-password");
        user.setRole(UserRole.ADMIN_TERRUM);
        user.setEnabled(true);
        user.markCreated(OffsetDateTime.now().minusDays(1));
        return user;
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
