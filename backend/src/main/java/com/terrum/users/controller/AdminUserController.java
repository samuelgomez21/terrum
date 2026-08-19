package com.terrum.users.controller;

import com.terrum.shared.pagination.PageResponse;
import com.terrum.users.dto.CreateUserRequest;
import com.terrum.users.dto.UserSummaryResponse;
import com.terrum.users.entity.UserRole;
import com.terrum.users.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final UserAccountService userAccountService;

    public AdminUserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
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
    UserSummaryResponse createUser(@Valid @RequestBody CreateUserRequest request, Authentication authentication) {
        UserRole actorRole = getActorRole(authentication);
        return userAccountService.createInternalUser(request, actorRole);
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
