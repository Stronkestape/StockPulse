package com.stockpulse.api.identity.web.dto;

import com.stockpulse.api.identity.domain.User;

public record UserSummary(
    Long id,
    String email,
    String fullName,
    boolean globalAdmin,
    Long primaryWarehouseId
) {
    public static UserSummary from(User user) {
        return new UserSummary(
        user.getId(),
        user.getEmail(),
        user.getFullName(),
        user.isGlobalAdmin(),
        user.getPrimaryWarehouseId()
        );
    }
}
    

