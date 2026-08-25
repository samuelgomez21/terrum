package com.terrum.identity.controller;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.identity.dto.AuthDtos.*;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/admin/me")
public class AccountController { private final UserAccountService users; private final ClientIpResolver ip; public AccountController(UserAccountService users, ClientIpResolver ip){this.users=users;this.ip=ip;}
 @GetMapping MeResponse me(Authentication auth){ UserAccount u=users.findByEmail(auth.getName()); return new MeResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.isEnabled());}
 @PostMapping("/password") GenericMessageResponse change(@Valid @RequestBody ChangePasswordRequest r, Authentication auth, HttpServletRequest req){ users.changePassword(auth.getName(), r.currentPassword(), r.newPassword(), r.confirmPassword(), ip.resolve(req)); return new GenericMessageResponse("Contrasena actualizada correctamente.");}
}
