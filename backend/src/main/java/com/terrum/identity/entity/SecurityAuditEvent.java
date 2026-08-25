package com.terrum.identity.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "identity_audit_events")
public class SecurityAuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=80) private String eventType;
    private Long actorUserId; private Long targetUserId;
    @Column(length=180) private String actorEmail; @Column(length=180) private String targetEmail;
    @Column(length=80) private String clientIp; @Column(length=600) private String metadata;
    @Column(nullable=false) private OffsetDateTime createdAt;
    public void setEventType(String v){eventType=v;} public void setActorUserId(Long v){actorUserId=v;} public void setTargetUserId(Long v){targetUserId=v;}
    public void setActorEmail(String v){actorEmail=v;} public void setTargetEmail(String v){targetEmail=v;} public void setClientIp(String v){clientIp=v;} public void setMetadata(String v){metadata=v;}
    public void setCreatedAt(OffsetDateTime v){createdAt=v;} public Long getId(){return id;} public String getEventType(){return eventType;} public String getMetadata(){return metadata;}
}
