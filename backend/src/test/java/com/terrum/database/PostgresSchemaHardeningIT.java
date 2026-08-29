package com.terrum.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.terrum.leads.entity.Lead;
import com.terrum.leads.repository.LeadRepository;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectDocument;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectDocumentRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.users.repository.UserAccountRepository;
import java.sql.Connection;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.flywaydb.core.Flyway;

class PostgresSchemaHardeningIT extends AbstractPostgresIntegrationTest {

    @Autowired private DataSource dataSource;
    @Autowired private Flyway flyway;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private LotRepository lotRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private ProjectDocumentRepository projectDocumentRepository;

    @Test
    void shouldUseRealPostgresDatasourceFromTestcontainers() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
            assertThat(connection.getMetaData().getURL()).contains("jdbc:postgresql://");
            assertThat(connection.getCatalog()).isEqualTo("terrum_it");
        }
    }

    @Test
    void shouldApplyFlywayV1ToV11AndStartWithHibernateValidate() {
        assertThatCode(() -> flyway.validate()).doesNotThrowAnyException();

        List<String> versions = jdbcTemplate.queryForList("""
                select version
                from flyway_schema_history
                where success = true and version is not null
                order by installed_rank
                """, String.class);

        assertThat(versions).containsExactly("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11");
    }

    @Test
    void shouldUsePostgresVendorMigrationWithoutH2AuxiliaryColumns() {
        List<String> indexes = jdbcTemplate.queryForList("""
                select indexname
                from pg_indexes
                where schemaname = 'public'
                """, String.class);
        List<String> h2AuxiliaryColumns = jdbcTemplate.queryForList("""
                select column_name
                from information_schema.columns
                where table_schema = 'public'
                  and column_name in ('email_lower', 'code_lower', 'slug_lower')
                """, String.class);

        assertThat(indexes)
                .contains("uq_users_email_lower", "uq_lots_project_code_lower", "uq_projects_slug_lower");
        assertThat(h2AuxiliaryColumns).isEmpty();
    }

    @Test
    void shouldEnforceCaseInsensitiveUserEmailUniquenessInPostgres() {
        userAccountRepository.saveAndFlush(validUser("Admin@Test.com"));

        assertThatThrownBy(() -> userAccountRepository.saveAndFlush(validUser("admin@test.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatCode(() -> userAccountRepository.saveAndFlush(validUser("otro-admin@test.com")))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldEnforceCaseInsensitiveLotCodeUniquenessOnlyInsideSameProjectInPostgres() {
        Project firstProject = projectRepository.saveAndFlush(validProject("lot-code-project-a"));
        Project secondProject = projectRepository.saveAndFlush(validProject("lot-code-project-b"));
        lotRepository.saveAndFlush(validLot(firstProject, "A-01"));

        assertThatThrownBy(() -> lotRepository.saveAndFlush(validLot(firstProject, "a-01")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatCode(() -> lotRepository.saveAndFlush(validLot(secondProject, "A-01")))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldEnforceCaseInsensitiveProjectSlugUniquenessInPostgres() {
        projectRepository.saveAndFlush(validProject("proyecto-verde"));

        assertThatThrownBy(() -> projectRepository.saveAndFlush(validProject("Proyecto-Verde")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldEnforceV8DomainConstraintsInPostgres() {
        Project project = projectRepository.saveAndFlush(validProject("v8-valid-project"));
        Lot lot = lotRepository.saveAndFlush(validLot(project, "V8-01"));
        ProjectDocument document = projectDocumentRepository.saveAndFlush(validDocument(project));
        Lead validLead = leadRepository.saveAndFlush(validLead(project, lot));

        assertThat(project.getId()).isNotNull();
        assertThat(lot.getId()).isNotNull();
        assertThat(document.getId()).isNotNull();
        assertThat(validLead.getId()).isNotNull();

        assertThatThrownBy(() -> jdbcTemplate.update("""
                insert into leads (full_name, phone, source, status, project_id, lot_id)
                values ('Lead fuente invalida', '3000000000', 'WHATSAPP_CLIENT_CONTROLLED', 'NEW', ?, ?)
                """, project.getId(), lot.getId())).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertProject("v8-negative-price-project", "-1.00", 0))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertLot(project.getId(), "NEG-PRICE", "1000.00", "-1.00"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertLot(project.getId(), "ZERO-AREA", "0.00", "100000000.00"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertLot(project.getId(), "NEG-AREA", "-1.00", "100000000.00"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertProject("v8-negative-sort-project", "100000000.00", -1))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertDocument(project.getId(), -1, 100L))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertDocument(project.getId(), 0, -1L))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldExposeExpectedForeignKeysInPostgres() {
        assertForeignKey("lots", "project_id");
        assertForeignKey("leads", "project_id");
        assertForeignKey("leads", "lot_id");
        assertForeignKey("project_documents", "project_id");
        assertForeignKey("two_factor_challenges", "user_id");
        assertForeignKey("password_reset_tokens", "user_id");
        assertForeignKey("user_invitations", "user_id");
    }

    @Test
    void shouldPreserveTimestampInstantForBogotaOffsetInPostgres() {
        OffsetDateTime bogotaTime = OffsetDateTime.of(2026, 8, 29, 9, 30, 0, 0, ZoneOffset.ofHours(-5));

        Long id = jdbcTemplate.queryForObject("""
                insert into users (full_name, email, password_hash, role, enabled, created_at, updated_at, credentials_changed_at, token_version)
                values ('Usuario Timestamp', 'timestamp-postgres@terrum.test', 'hash', 'VENDEDOR', true, ?, ?, ?, 0)
                returning id
                """, Long.class, bogotaTime, bogotaTime, bogotaTime);

        OffsetDateTime stored = jdbcTemplate.queryForObject(
                "select created_at from users where id = ?", OffsetDateTime.class, id);

        assertThat(stored.toInstant()).isEqualTo(bogotaTime.toInstant());
    }

    @Test
    void shouldEnforceIdentityConstraintsAndCascadeDeleteUserRecordsInPostgres() {
        Long userId = userAccountRepository.saveAndFlush(validUser("identity-owner@terrum.test")).getId();
        Long inviterId = userAccountRepository.saveAndFlush(validUser("identity-inviter@terrum.test")).getId();
        UUID challengePublicId = UUID.randomUUID();

        jdbcTemplate.update("""
                insert into two_factor_challenges (public_id, user_id, code_hash, attempts, max_attempts, expires_at, created_at, last_sent_at, client_ip)
                values (?, ?, '2fa-hash', 0, 5, now() + interval '10 minutes', now(), now(), '127.0.0.1')
                """, challengePublicId, userId);
        jdbcTemplate.update("""
                insert into password_reset_tokens (user_id, token_hash, expires_at, created_at, requested_ip)
                values (?, 'reset-token-hash-postgres', now() + interval '10 minutes', now(), '127.0.0.1')
                """, userId);
        jdbcTemplate.update("""
                insert into user_invitations (user_id, token_hash, role, expires_at, created_at, last_sent_at, invited_by_user_id)
                values (?, 'invitation-token-hash-postgres', 'VENDEDOR', now() + interval '10 minutes', now(), now(), ?)
                """, userId, inviterId);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                insert into user_invitations (user_id, token_hash, role, expires_at, created_at, last_sent_at)
                values (?, 'invalid-role-token-hash-postgres', 'COMPRADOR', now() + interval '10 minutes', now(), now())
                """, userId)).isInstanceOf(DataIntegrityViolationException.class);

        jdbcTemplate.update("delete from users where id = ?", userId);

        Integer twoFactorCount = jdbcTemplate.queryForObject("select count(*) from two_factor_challenges where user_id = ?", Integer.class, userId);
        Integer resetCount = jdbcTemplate.queryForObject("select count(*) from password_reset_tokens where user_id = ?", Integer.class, userId);
        Integer invitationCount = jdbcTemplate.queryForObject("select count(*) from user_invitations where user_id = ?", Integer.class, userId);
        assertThat(twoFactorCount).isZero();
        assertThat(resetCount).isZero();
        assertThat(invitationCount).isZero();

        jdbcTemplate.update("delete from users where id = ?", inviterId);
    }

    private void assertForeignKey(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject("""
                select count(*)
                from information_schema.table_constraints tc
                join information_schema.key_column_usage kcu
                  on tc.constraint_name = kcu.constraint_name
                 and tc.table_schema = kcu.table_schema
                where tc.table_schema = 'public'
                  and tc.constraint_type = 'FOREIGN KEY'
                  and tc.table_name = ?
                  and kcu.column_name = ?
                """, Integer.class, tableName, columnName);

        assertThat(count).isEqualTo(1);
    }

    private void insertProject(String slug, String startingPrice, int sortOrder) {
        jdbcTemplate.update("""
                insert into projects (name, slug, location, description, status, starting_price, area_range, featured, published, sort_order)
                values (?, ?, 'Quimbaya, Quindio', 'Proyecto invalido', 'ACTIVE', ?::numeric, '1000 m2', false, true, ?)
                """, "Proyecto " + slug, slug, startingPrice, sortOrder);
    }

    private void insertLot(Long projectId, String code, String area, String price) {
        jdbcTemplate.update("""
                insert into lots (project_id, code, area_square_meters, price, status)
                values (?, ?, ?::numeric, ?::numeric, 'AVAILABLE')
                """, projectId, code, area, price);
    }

    private void insertDocument(Long projectId, int sortOrder, Long sizeBytes) {
        jdbcTemplate.update("""
                insert into project_documents (project_id, type, storage_key, public_url, original_filename, content_type, size_bytes, sort_order)
                values (?, 'GALLERY_IMAGE', 'it/file.jpg', 'http://localhost/file.jpg', 'file.jpg', 'image/jpeg', ?, ?)
                """, projectId, sizeBytes, sortOrder);
    }
}
