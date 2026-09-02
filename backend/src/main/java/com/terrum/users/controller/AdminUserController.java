package com.terrum.users.controller;

import com.terrum.shared.pagination.PageResponse;
import com.terrum.users.dto.CreateUserRequest;
import com.terrum.users.dto.UserSummaryResponse;
import com.terrum.users.dto.UpdateUserRequest;
import com.terrum.identity.dto.AuthDtos.*;
import jakarta.servlet.http.HttpServletRequest;
import com.terrum.auth.rate.ClientIpResolver;
import com.terrum.users.entity.UserRole;
import com.terrum.users.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final UserAccountService userAccountService;
    private final ClientIpResolver clientIpResolver;

    public AdminUserController(UserAccountService userAccountService, ClientIpResolver clientIpResolver) {
        this.userAccountService = userAccountService;
        this.clientIpResolver = clientIpResolver;
    }

    @GetMapping
    PageResponse<UserSummaryResponse> findUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication
    ) {
        UserRole actorRole = getActorRole(authentication);
        return userAccountService.findUsers(search, role, enabled, page, size, actorRole);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserSummaryResponse createUser(@Valid @RequestBody CreateUserRequest request, Authentication authentication, HttpServletRequest httpRequest) {
        UserRole actorRole = getActorRole(authentication);
        return userAccountService.createInternalUser(request, actorRole, authentication.getName(), clientIpResolver.resolve(httpRequest));
    }

    @PatchMapping("/{id}")
    UserSummaryResponse updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request, Authentication authentication, HttpServletRequest httpRequest) {
        return userAccountService.updateUser(id, request.fullName(), request.role(), request.enabled(), getActorRole(authentication), authentication.getName(), clientIpResolver.resolve(httpRequest));
    }

    @PostMapping("/{id}/resend-invitation")
    GenericMessageResponse resendInvitation(@PathVariable Long id, Authentication authentication, HttpServletRequest httpRequest) {
        userAccountService.resendInvitation(id, getActorRole(authentication), authentication.getName(), clientIpResolver.resolve(httpRequest));
        return new GenericMessageResponse("Invitacion reenviada si aplica.");
    }

    private UserRole getActorRole(Authentication authentication) {
        if (authentication != null && authentication.getAuthorities() != null) {
            if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
                return UserRole.SUPER_ADMIN;
            }
            if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN_TERRUM"))) {
                return UserRole.ADMIN_TERRUM;
            }
        }
        return null;
    }
}
