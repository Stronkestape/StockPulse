package com.stockpulse.api.identity.service;

import com.stockpulse.api.common.error.ApiException;
import com.stockpulse.api.common.security.AuthenticatedUser;
import com.stockpulse.api.identity.domain.Permission;
import com.stockpulse.api.identity.domain.User;
import com.stockpulse.api.identity.domain.UserWarehouseRole;
import com.stockpulse.api.identity.repository.UserRepository;
import com.stockpulse.api.identity.repository.UserWarehouseRoleRepository;
import com.stockpulse.api.identity.web.dto.PermissionResponse;
import com.stockpulse.api.identity.web.dto.UserSummary;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionService {

    private final UserRepository userRepository;
    private final UserWarehouseRoleRepository userWarehouseRoleRepository;

    public PermissionService(
        UserRepository userRepository,
        UserWarehouseRoleRepository userWarehouseRoleRepository
    ) {
        this.userRepository = userRepository;
        this.userWarehouseRoleRepository = userWarehouseRoleRepository;
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUserSummary(Long userId) {
        return UserSummary.from(loadActiveUser(userId));
    }

    @Transactional(readOnly = true)
    public PermissionResponse getPermissionForUser(Long userId) {
        User user = loadActiveUser(userId);

        List<UserWarehouseRole> roles = userWarehouseRoleRepository.findAllByUserId(userId);
        Map<Long, List<String>> warehousePermissions = new LinkedHashMap<>();

        for (UserWarehouseRole userWarehouseRole : roles) {
            List<String> codes = userWarehouseRole.getRole().permissions().stream()
                .map(Permission::code)
                .sorted()
                .toList();
            warehousePermissions.put(userWarehouseRole.getWarehouseId(), codes);
        }

        return new PermissionResponse(
            user.getPermissionsVersion(),
            user.isGlobalAdmin(),
            warehousePermissions
        );
    }

    @Transactional(readOnly = true)
    public void requirePermission(AuthenticatedUser principal, Long warehouseId, Permission required) {
        Objects.requireNonNull(required, "required permission must not be null");
        if (principal == null) {
            throw ApiException.unauthorized("Authentication is required.");
        }

        User user = loadActiveUser(principal.userId());
        if (user.isGlobalAdmin()) {
            return;
        }

        if (warehouseId == null) {
            throw ApiException.forbidden("Missing required permission: " + required.code());
        }

        boolean allowed = userWarehouseRoleRepository
            .findByUserIdAndWarehouseId(user.getId(), warehouseId)
            .map(r -> r.getRole().permissions().contains(required))
            .orElse(false);

        if (!allowed) {
            throw ApiException.forbidden("Missing required permission: " + required.code());
        }
    }

    @Transactional(readOnly = true)
    public void requireGlobalAdmin(AuthenticatedUser principal) {
        if (principal == null) {
            throw ApiException.unauthorized("Authentication is required.");
        }

        User user = loadActiveUser(principal.userId());
        if (!user.isGlobalAdmin()) {
            throw ApiException.forbidden("Global admin access is required.");
        }
    }

    private User loadActiveUser(Long userId) {
        if (userId == null) {
            throw ApiException.unauthorized("User is not active.");
        }

        return userRepository.findById(userId)
            .filter(User::isActive)
            .orElseThrow(() -> ApiException.unauthorized("User is not active."));
    }
}
