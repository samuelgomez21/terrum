package com.terrum.identity.service;
import com.terrum.identity.entity.SecurityAuditEvent;
import com.terrum.identity.repository.SecurityAuditEventRepository;
import com.terrum.users.entity.UserAccount;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
@Service public class SecurityAuditService {
 private final SecurityAuditEventRepository repo; public SecurityAuditService(SecurityAuditEventRepository repo){this.repo=repo;}
 public void record(String type, UserAccount actor, UserAccount target, String ip, String metadata){ SecurityAuditEvent e=new SecurityAuditEvent(); e.setEventType(type); e.setActorUserId(actor==null?null:actor.getId()); e.setTargetUserId(target==null?null:target.getId()); e.setActorEmail(actor==null?null:actor.getEmail()); e.setTargetEmail(target==null?null:target.getEmail()); e.setClientIp(ip); e.setMetadata(metadata==null?null:metadata.substring(0, Math.min(600, metadata.length()))); e.setCreatedAt(OffsetDateTime.now()); repo.save(e);}
}
