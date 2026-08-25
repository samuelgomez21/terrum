package com.terrum.identity.entity;
import com.terrum.users.entity.*;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="user_invitations")
public class UserInvitation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="user_id") private UserAccount user;
 @Column(nullable=false, unique=true) private String tokenHash; @Enumerated(EnumType.STRING) @Column(nullable=false,length=40) private UserRole role; @Column(nullable=false) private OffsetDateTime expiresAt; private OffsetDateTime consumedAt; private OffsetDateTime revokedAt; @Column(nullable=false) private OffsetDateTime createdAt; @Column(nullable=false) private OffsetDateTime lastSentAt; private Long invitedByUserId;
 public Long getId(){return id;} public UserAccount getUser(){return user;} public void setUser(UserAccount v){user=v;} public String getTokenHash(){return tokenHash;} public void setTokenHash(String v){tokenHash=v;} public UserRole getRole(){return role;} public void setRole(UserRole v){role=v;} public OffsetDateTime getExpiresAt(){return expiresAt;} public void setExpiresAt(OffsetDateTime v){expiresAt=v;} public OffsetDateTime getConsumedAt(){return consumedAt;} public void setConsumedAt(OffsetDateTime v){consumedAt=v;} public OffsetDateTime getRevokedAt(){return revokedAt;} public void setRevokedAt(OffsetDateTime v){revokedAt=v;} public OffsetDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(OffsetDateTime v){createdAt=v;} public OffsetDateTime getLastSentAt(){return lastSentAt;} public void setLastSentAt(OffsetDateTime v){lastSentAt=v;} public Long getInvitedByUserId(){return invitedByUserId;} public void setInvitedByUserId(Long v){invitedByUserId=v;}
}
