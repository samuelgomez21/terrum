package com.terrum.identity.repository;
import com.terrum.identity.entity.TwoFactorChallenge;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface TwoFactorChallengeRepository extends JpaRepository<TwoFactorChallenge, Long> {
 Optional<TwoFactorChallenge> findByPublicId(UUID publicId);
 @Modifying @Query("update TwoFactorChallenge c set c.consumedAt=:now where c.user.id=:userId and c.consumedAt is null") void consumeOpenForUser(@Param("userId") Long userId,@Param("now") OffsetDateTime now);
}
