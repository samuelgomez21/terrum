package com.terrum.users.service;

import com.terrum.identity.entity.UserInvitation;
import com.terrum.identity.repository.UserInvitationRepository;
import com.terrum.identity.service.*;
import com.terrum.mail.TerrumMailService;
import com.terrum.shared.pagination.PageResponse;
import com.terrum.shared.pagination.PaginationGuard;
import com.terrum.shared.persistence.LikePattern;
import com.terrum.users.dto.*;
import com.terrum.users.entity.*;
import com.terrum.users.repository.UserAccountRepository;
import java.time.OffsetDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class UserAccountService {
    private final UserAccountRepository userAccountRepository; private final PasswordEncoder passwordEncoder; private final UserInvitationRepository invitations; private final SecretTokenService secrets; private final TerrumMailService mail; private final SecurityAuditService audit; private final IdentityAuthService identityAuthService;
    public UserAccountService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder, UserInvitationRepository invitations, SecretTokenService secrets, TerrumMailService mail, SecurityAuditService audit, IdentityAuthService identityAuthService) { this.userAccountRepository=userAccountRepository; this.passwordEncoder=passwordEncoder; this.invitations=invitations; this.secrets=secrets; this.mail=mail; this.audit=audit; this.identityAuthService=identityAuthService; }

    @Transactional public UserSummaryResponse registerBuyer(RegisterBuyerRequest request) { return createUserWithPassword(request.fullName(), request.email(), request.password(), UserRole.COMPRADOR, true); }

    @Transactional public UserSummaryResponse createInternalUser(CreateUserRequest request, UserRole actorRole) {
        return createInternalUser(request, actorRole, null, null);
    }

    @Transactional public UserSummaryResponse createInternalUser(CreateUserRequest request, UserRole actorRole, String actorEmail, String ip) {
        if (request.role() == UserRole.SUPER_ADMIN && actorRole != UserRole.SUPER_ADMIN) throw new AccessDeniedException("Solo un Superadministrador puede crear otro Superadministrador");
        if (request.role() == UserRole.COMPRADOR) throw new IllegalArgumentException("No se permite registro publico ni compradores desde administracion");
        if (actorRole != UserRole.SUPER_ADMIN && (request.password() == null || request.password().isBlank())) throw new AccessDeniedException("Solo SUPER_ADMIN puede invitar usuarios administrativos");
        if (request.password() != null && !request.password().isBlank()) return createUserWithPassword(request.fullName(), request.email(), request.password(), request.role(), request.enabled());
        UserAccount actor=actorEmail==null?null:userAccountRepository.findByEmailIgnoreCase(actorEmail).orElse(null);
        String cleanEmail=request.email().trim().toLowerCase(); if(userAccountRepository.existsByEmailIgnoreCase(cleanEmail)) throw new IllegalArgumentException("Ya existe un usuario registrado con ese correo");
        OffsetDateTime now=OffsetDateTime.now(); UserAccount user=new UserAccount(); user.setFullName(request.fullName().trim()); user.setEmail(cleanEmail); user.setPasswordHash(passwordEncoder.encode(secrets.urlToken())); user.setRole(request.role()); user.setEnabled(false); user.markCreated(now); user=userAccountRepository.save(user);
        String token=createInvitationToken(user, actor==null?null:actor.getId(), now); mail.sendInvitation(user.getEmail(), token); audit.record("USER_INVITED", actor, user, ip, "role="+request.role()); return toResponse(user);
    }

    @Transactional(readOnly = true) public PageResponse<UserSummaryResponse> findUsers(String search, UserRole role, Boolean enabled, int page, int size, UserRole actorRole) {
        if (actorRole == UserRole.ADMIN_TERRUM && role == UserRole.SUPER_ADMIN) throw new AccessDeniedException("Un administrador de Terrum no puede consultar usuarios Superadministradores");
        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_ADMIN_PAGE); int safeSize = Math.clamp(size, 1, 50); String searchPattern = LikePattern.containsLowercase(search); UserRole excludeRole = (actorRole == UserRole.ADMIN_TERRUM) ? UserRole.SUPER_ADMIN : null;
        return PageResponse.from(userAccountRepository.searchUsers(searchPattern, role, excludeRole, enabled, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))).map(this::toResponse));
    }

    @Transactional public UserSummaryResponse updateUser(Long id, String fullName, UserRole role, Boolean enabled, UserRole actorRole, String actorEmail, String ip){
        if(actorRole!=UserRole.SUPER_ADMIN) throw new AccessDeniedException("Solo SUPER_ADMIN puede administrar usuarios"); UserAccount actor=userAccountRepository.findByEmailIgnoreCase(actorEmail).orElse(null); UserAccount user=userAccountRepository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Usuario no encontrado")); if(actor!=null && actor.getId().equals(user.getId()) && role!=null && role!=user.getRole()) throw new AccessDeniedException("No puedes escalar o cambiar tu propio rol"); if(role==UserRole.COMPRADOR) throw new IllegalArgumentException("Rol no permitido para usuarios administrativos"); if(fullName!=null && !fullName.isBlank()) user.setFullName(fullName.trim()); if(role!=null) user.setRole(role); if(enabled!=null){ user.setEnabled(enabled); user.bumpTokenVersion(OffsetDateTime.now()); audit.record(enabled?"USER_ENABLED":"USER_DISABLED", actor, user, ip, null);} user.markUpdated(OffsetDateTime.now()); return toResponse(userAccountRepository.save(user)); }

    @Transactional public void resendInvitation(Long id, UserRole actorRole, String actorEmail, String ip){ if(actorRole!=UserRole.SUPER_ADMIN) throw new AccessDeniedException("Solo SUPER_ADMIN puede reenviar invitaciones"); UserAccount user=userAccountRepository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Usuario no encontrado")); OffsetDateTime now=OffsetDateTime.now(); invitations.revokeOpenForUser(user.getId(), now); String token=createInvitationToken(user, userAccountRepository.findByEmailIgnoreCase(actorEmail).map(UserAccount::getId).orElse(null), now); mail.sendInvitation(user.getEmail(), token); }

    @Transactional public void acceptInvitation(String token,String password,String confirm,String ip){ identityAuthService.validatePassword(password, confirm); OffsetDateTime now=OffsetDateTime.now(); UserInvitation inv=invitations.findByTokenHash(secrets.sha256(token)).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invitacion invalida o expirada")); if(inv.getConsumedAt()!=null || inv.getRevokedAt()!=null || inv.getExpiresAt().isBefore(now)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invitacion invalida o expirada"); UserAccount u=inv.getUser(); u.setPasswordHash(passwordEncoder.encode(password)); u.setEnabled(true); u.bumpTokenVersion(now); inv.setConsumedAt(now); userAccountRepository.save(u); invitations.save(inv); audit.record("USER_ACTIVATED", u, u, ip, null); }

    @Transactional public void changePassword(String email, String current, String password, String confirm, String ip){ identityAuthService.validatePassword(password, confirm); UserAccount u=userAccountRepository.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"No autenticado")); if(!passwordEncoder.matches(current, u.getPasswordHash())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La contrasena actual no es correcta"); OffsetDateTime now=OffsetDateTime.now(); u.setPasswordHash(passwordEncoder.encode(password)); u.bumpTokenVersion(now); userAccountRepository.save(u); audit.record("PASSWORD_CHANGED", u, u, ip, null); mail.sendPasswordChanged(u.getEmail()); }

    @Transactional(readOnly=true) public UserAccount findByEmail(String email){ return userAccountRepository.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Usuario no encontrado"));}

    private String createInvitationToken(UserAccount user, Long actorId, OffsetDateTime now){ String token=secrets.urlToken(); UserInvitation inv=new UserInvitation(); inv.setUser(user); inv.setRole(user.getRole()); inv.setTokenHash(secrets.sha256(token)); inv.setCreatedAt(now); inv.setLastSentAt(now); inv.setExpiresAt(now.plusDays(3)); inv.setInvitedByUserId(actorId); invitations.save(inv); return token; }
    private UserSummaryResponse createUserWithPassword(String fullName, String email, String password, UserRole role, boolean enabled) { String cleanEmail=email.trim().toLowerCase(); if(userAccountRepository.existsByEmailIgnoreCase(cleanEmail)) throw new IllegalArgumentException("Ya existe un usuario registrado con ese correo"); UserAccount user=new UserAccount(); user.setFullName(fullName.trim()); user.setEmail(cleanEmail); user.setPasswordHash(passwordEncoder.encode(password)); user.setRole(role); user.setEnabled(enabled); user.markCreated(OffsetDateTime.now()); return toResponse(userAccountRepository.save(user)); }
    private UserSummaryResponse toResponse(UserAccount user) { return new UserSummaryResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.isEnabled(), user.getCreatedAt(), invitationStatus(user)); }
    private String invitationStatus(UserAccount user){ return invitations.findFirstByUserIdOrderByCreatedAtDesc(user.getId()).map(i->{ OffsetDateTime now=OffsetDateTime.now(); if(i.getConsumedAt()!=null) return "ACCEPTED"; if(i.getRevokedAt()!=null) return "REVOKED"; if(i.getExpiresAt().isBefore(now)) return "EXPIRED"; return "PENDING"; }).orElse(user.isEnabled()?"ACTIVE":"NONE"); }
}
