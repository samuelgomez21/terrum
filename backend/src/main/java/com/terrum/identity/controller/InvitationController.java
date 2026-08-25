package com.terrum.identity.controller;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.identity.dto.AuthDtos.*;
import com.terrum.users.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/auth/invitations")
public class InvitationController { private final UserAccountService users; private final ClientIpResolver ip; public InvitationController(UserAccountService users, ClientIpResolver ip){this.users=users;this.ip=ip;}
 @PostMapping("/accept") GenericMessageResponse accept(@Valid @RequestBody AcceptInvitationRequest r, HttpServletRequest req){ users.acceptInvitation(r.token(), r.password(), r.confirmPassword(), ip.resolve(req)); return new GenericMessageResponse("Cuenta activada correctamente.");}
}
