package com.stockpulse.api.identity.web.dto;

public record AuthResponse(
    String accessToken,
    UserSummary user
) {
    
}
