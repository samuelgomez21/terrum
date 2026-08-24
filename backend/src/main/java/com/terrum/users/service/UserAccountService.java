package com.terrum.users.service;

import com.terrum.shared.pagination.PageResponse;
import com.terrum.shared.pagination.PaginationGuard;
import com.terrum.shared.persistence.LikePattern;
import com.terrum.users.dto.CreateUserRequest;
import com.terrum.users.dto.RegisterBuyerRequest;
import com.terrum.users.dto.UserSummaryResponse;
import com.terrum.users.entity.UserAccount;
import com.terrum.users.entity.UserRole;
import com.terrum.users.repository.UserAccountRepository;
import java.time.OffsetDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserSummaryResponse registerBuyer(RegisterBuyerRequest request) {
        return createUser(request.fullName(), request.email(), request.password(), UserRole.COMPRADOR, true);
    }

    @Transactional
    public UserSummaryResponse createInternalUser(CreateUserRequest request, UserRole actorRole) {
        if (request.role() == UserRole.SUPER_ADMIN && actorRole != UserRole.SUPER_ADMIN) {
            throw new AccessDeniedException("Solo un Superadministrador puede crear otro Superadministrador");
        }
        return createUser(request.fullName(), request.email(), request.password(), request.role(), request.enabled());
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> findUsers(String search, UserRole role, Boolean enabled, int page, int size, UserRole actorRole) {
        if (actorRole == UserRole.ADMIN_TERRUM && role == UserRole.SUPER_ADMIN) {
            throw new AccessDeniedException("Un administrador de Terrum no puede consultar usuarios Superadministradores");
        }

        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_ADMIN_PAGE);
        int safeSize = Math.clamp(size, 1, 50);
        String searchPattern = LikePattern.containsLowercase(search);

        UserRole excludeRole = (actorRole == UserRole.ADMIN_TERRUM) ? UserRole.SUPER_ADMIN : null;

        return PageResponse.from(userAccountRepository.searchUsers(
                searchPattern,
                role,
                excludeRole,
                enabled,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).map(this::toResponse));
    }

    private UserSummaryResponse createUser(String fullName, String email, String password, UserRole role, boolean enabled) {
        String cleanEmail = email.trim().toLowerCase();

        if (userAccountRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("Ya existe un usuario registrado con ese correo");
        }

        UserAccount user = new UserAccount();
        user.setFullName(fullName.trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEnabled(enabled);
        user.markCreated(OffsetDateTime.now());

        return toResponse(userAccountRepository.save(user));
    }

    private UserSummaryResponse toResponse(UserAccount user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
