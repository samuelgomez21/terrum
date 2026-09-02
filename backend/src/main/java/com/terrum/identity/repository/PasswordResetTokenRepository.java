package com.terrum.identity.repository;
import com.terrum.identity.entity.PasswordResetToken;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> { Optional<PasswordResetToken> findByTokenHash(String tokenHash); @Modifying @Query("update PasswordResetToken t set t.consumedAt=:now where t.user.id=:userId and t.consumedAt is null") void consumeOpenForUser(@Param("userId") Long userId,@Param("now") OffsetDateTime now);}
