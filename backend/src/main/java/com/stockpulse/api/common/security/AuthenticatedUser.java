package com.stockpulse.api.common.security;

public record AuthenticatedUser(
    Long userId,
    String email,
    boolean globalAdmin,
    int permissionsVersion
) {}
