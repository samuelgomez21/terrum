package com.terrum.identity.service;

import com.terrum.auth.dto.LoginResponse;
import com.terrum.auth.security.JwtService;
import com.terrum.identity.entity.*;
import com.terrum.identity.repository.*;
import com.terrum.mail.TerrumMailService;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.repository.UserAccountRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class IdentityAuthService {
 private static final int TWO_FACTOR_MINUTES=8; private static final int RESET_MINUTES=30;
 private final UserAccountRepository users; private final TwoFactorChallengeRepository challenges; private final PasswordResetTokenRepository resets; private final SecretTokenService secrets; private final PasswordEncoder encoder; private final TerrumMailService mail; private final JwtService jwt; private final SecurityAuditService audit;
 public IdentityAuthService(UserAccountRepository users,TwoFactorChallengeRepository challenges,PasswordResetTokenRepository resets,SecretTokenService secrets,PasswordEncoder encoder,TerrumMailService mail,JwtService jwt,SecurityAuditService audit){this.users=users;this.challenges=challenges;this.resets=resets;this.secrets=secrets;this.encoder=encoder;this.mail=mail;this.jwt=jwt;this.audit=audit;}
 @Transactional public LoginResponse createTwoFactorChallenge(String email,String ip){ UserAccount user=users.findByEmailIgnoreCase(email).orElseThrow(()->new BadCredentialsException("Credenciales invalidas")); if(!user.isEnabled()) throw new BadCredentialsException("Credenciales invalidas"); OffsetDateTime now=OffsetDateTime.now(); challenges.consumeOpenForUser(user.getId(), now); String code=secrets.numericCode(6); TwoFactorChallenge c=new TwoFactorChallenge(); c.setPublicId(UUID.randomUUID()); c.setUser(user); c.setCodeHash(encoder.encode(code)); c.setAttempts(0); c.setMaxAttempts(5); c.setCreatedAt(now); c.setLastSentAt(now); c.setExpiresAt(now.plusMinutes(TWO_FACTOR_MINUTES)); c.setClientIp(ip); challenges.save(c); mail.sendTwoFactorCode(user.getEmail(), code, TWO_FACTOR_MINUTES); return LoginResponse.twoFactor(c.getPublicId(), c.getExpiresAt());}
 @Transactional public LoginResponse verifyTwoFactor(UUID publicId,String code,String ip){ OffsetDateTime now=OffsetDateTime.now(); TwoFactorChallenge c=challenges.findByPublicId(publicId).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Codigo invalido o expirado")); if(c.getConsumedAt()!=null || c.getExpiresAt().isBefore(now) || c.getAttempts()>=c.getMaxAttempts()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Codigo invalido o expirado"); if(!encoder.matches(code, c.getCodeHash())){ c.setAttempts(c.getAttempts()+1); challenges.save(c); throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Codigo invalido o expirado"); } UserAccount u=c.getUser(); if(!u.isEnabled()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Codigo invalido o expirado"); c.setConsumedAt(now); challenges.save(c); audit.record("LOGIN_2FA_SUCCESS", u, u, ip, null); String role=u.getRole().name(); String token=jwt.generateToken(new User(u.getEmail(), u.getPasswordHash(), u.isEnabled(), true, true, true, List.of(new SimpleGrantedAuthority("ROLE_"+role))), u.getTokenVersion()); return LoginResponse.authenticated("Bearer", token, role);}
 @Transactional public void resendTwoFactor(UUID publicId,String ip){ OffsetDateTime now=OffsetDateTime.now(); TwoFactorChallenge old=challenges.findByPublicId(publicId).orElseThrow(()->new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"No fue posible reenviar el codigo")); if(old.getConsumedAt()!=null || old.getExpiresAt().isBefore(now) || old.getLastSentAt().plusSeconds(45).isAfter(now)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Espera antes de reenviar el codigo"); old.setConsumedAt(now); challenges.save(old); createTwoFactorChallenge(old.getUser().getEmail(), ip);}
 @Transactional public void requestPasswordReset(String email,String ip){ OffsetDateTime now=OffsetDateTime.now(); users.findByEmailIgnoreCase(email.trim().toLowerCase()).filter(UserAccount::isEnabled).ifPresent(u->{ resets.consumeOpenForUser(u.getId(), now); String token=secrets.urlToken(); PasswordResetToken r=new PasswordResetToken(); r.setUser(u); r.setTokenHash(secrets.sha256(token)); r.setCreatedAt(now); r.setExpiresAt(now.plusMinutes(RESET_MINUTES)); r.setRequestedIp(ip); resets.save(r); mail.sendPasswordReset(u.getEmail(), token); audit.record("PASSWORD_RESET_REQUESTED", null, u, ip, null); });}
 @Transactional public void resetPassword(String token,String password,String confirm,String ip){ validatePassword(password, confirm); OffsetDateTime now=OffsetDateTime.now(); PasswordResetToken r=resets.findByTokenHash(secrets.sha256(token)).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Token invalido o expirado")); if(r.getConsumedAt()!=null || r.getExpiresAt().isBefore(now)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Token invalido o expirado"); UserAccount u=r.getUser(); u.setPasswordHash(encoder.encode(password)); u.bumpTokenVersion(now); r.setConsumedAt(now); resets.consumeOpenForUser(u.getId(), now); users.save(u); resets.save(r); audit.record("PASSWORD_RESET_COMPLETED", null, u, ip, null); mail.sendPasswordChanged(u.getEmail());}
 public void validatePassword(String password,String confirm){ if(!password.equals(confirm)) throw new IllegalArgumentException("La confirmacion de contrasena no coincide"); if(password.length()<10 || password.length()>80) throw new IllegalArgumentException("La contrasena debe tener entre 10 y 80 caracteres"); if(password.chars().noneMatch(Character::isLetter) || password.chars().noneMatch(Character::isDigit)) throw new IllegalArgumentException("La contrasena debe incluir letras y numeros");}
}
