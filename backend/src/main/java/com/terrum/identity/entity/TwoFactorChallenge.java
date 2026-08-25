package com.terrum.identity.entity;

import com.terrum.users.entity.UserAccount;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity @Table(name="two_factor_challenges")
public class TwoFactorChallenge {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false, unique=true) private UUID publicId;
 @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="user_id") private UserAccount user;
 @Column(nullable=false) private String codeHash; @Column(nullable=false) private int attempts; @Column(nullable=false) private int maxAttempts;
 @Column(nullable=false) private OffsetDateTime expiresAt; private OffsetDateTime consumedAt; @Column(nullable=false) private OffsetDateTime createdAt; @Column(nullable=false) private OffsetDateTime lastSentAt; @Column(length=80) private String clientIp;
 public Long getId(){return id;} public UUID getPublicId(){return publicId;} public void setPublicId(UUID v){publicId=v;} public UserAccount getUser(){return user;} public void setUser(UserAccount v){user=v;}
 public String getCodeHash(){return codeHash;} public void setCodeHash(String v){codeHash=v;} public int getAttempts(){return attempts;} public void setAttempts(int v){attempts=v;} public int getMaxAttempts(){return maxAttempts;} public void setMaxAttempts(int v){maxAttempts=v;}
 public OffsetDateTime getExpiresAt(){return expiresAt;} public void setExpiresAt(OffsetDateTime v){expiresAt=v;} public OffsetDateTime getConsumedAt(){return consumedAt;} public void setConsumedAt(OffsetDateTime v){consumedAt=v;}
 public OffsetDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(OffsetDateTime v){createdAt=v;} public OffsetDateTime getLastSentAt(){return lastSentAt;} public void setLastSentAt(OffsetDateTime v){lastSentAt=v;} public String getClientIp(){return clientIp;} public void setClientIp(String v){clientIp=v;}
 public boolean isConsumed(){return consumedAt!=null;}
}
