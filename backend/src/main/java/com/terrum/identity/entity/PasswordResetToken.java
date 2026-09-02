package com.terrum.identity.entity;
import com.terrum.users.entity.UserAccount;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="password_reset_tokens")
public class PasswordResetToken {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="user_id") private UserAccount user;
 @Column(nullable=false, unique=true) private String tokenHash; @Column(nullable=false) private OffsetDateTime expiresAt; private OffsetDateTime consumedAt; @Column(nullable=false) private OffsetDateTime createdAt; @Column(length=80) private String requestedIp;
 public Long getId(){return id;} public UserAccount getUser(){return user;} public void setUser(UserAccount v){user=v;} public String getTokenHash(){return tokenHash;} public void setTokenHash(String v){tokenHash=v;} public OffsetDateTime getExpiresAt(){return expiresAt;} public void setExpiresAt(OffsetDateTime v){expiresAt=v;} public OffsetDateTime getConsumedAt(){return consumedAt;} public void setConsumedAt(OffsetDateTime v){consumedAt=v;} public OffsetDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(OffsetDateTime v){createdAt=v;} public String getRequestedIp(){return requestedIp;} public void setRequestedIp(String v){requestedIp=v;}
}
