package com.terrum.users.repository;

import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT user FROM UserAccount user
            WHERE (:role IS NULL OR user.role = :role)
              AND (:excludeRole IS NULL OR user.role != :excludeRole)
              AND (:enabled IS NULL OR user.enabled = :enabled)
              AND (:searchPattern IS NULL OR LOWER(user.fullName) LIKE :searchPattern escape '!'
                   OR LOWER(user.email) LIKE :searchPattern escape '!')
            """)
    Page<UserAccount> searchUsers(
            @Param("searchPattern") String searchPattern,
            @Param("role") UserRole role,
            @Param("excludeRole") UserRole excludeRole,
            @Param("enabled") Boolean enabled,
            Pageable pageable
    );
}
