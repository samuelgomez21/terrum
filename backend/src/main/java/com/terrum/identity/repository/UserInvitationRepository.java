package com.terrum.identity.repository;
import com.terrum.identity.entity.UserInvitation;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface UserInvitationRepository extends JpaRepository<UserInvitation, Long> { Optional<UserInvitation> findByTokenHash(String tokenHash); Optional<UserInvitation> findFirstByUserIdOrderByCreatedAtDesc(Long userId); @Modifying @Query("update UserInvitation i set i.revokedAt=:now where i.user.id=:userId and i.consumedAt is null and i.revokedAt is null") void revokeOpenForUser(@Param("userId") Long userId,@Param("now") OffsetDateTime now);}
