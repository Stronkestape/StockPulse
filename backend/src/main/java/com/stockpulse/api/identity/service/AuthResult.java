package com.stockpulse.api.identity.service;

import com.stockpulse.api.identity.web.dto.AuthResponse;

public record AuthResult(
    AuthResponse response,
    String rawRefreshToken
) {
}
