package com.stockpulse.api.identity.web;

import com.stockpulse.api.common.error.ApiException;
import com.stockpulse.api.identity.service.AuthResult;
import com.stockpulse.api.identity.service.AuthService;
import com.stockpulse.api.identity.web.dto.AuthResponse;
import com.stockpulse.api.identity.web.dto.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "sp_refresh_token";
    private static final String XSRF_COOKIE_NAME = "XSRF-TOKEN";
    private static final String XSRF_HEADER_NAME = "X-XSRF-TOKEN";

    private final AuthService authService;
    private final long refreshTokenDays;
    private final boolean cookieSecure;

    public AuthController(
        AuthService authService,
        @Value("${app.jwt.refresh-token-days}") long refreshTokenDays,
        @Value("${app.jwt.cookie-secure}") boolean cookieSecure
    ) {
        this.authService = authService;
        this.refreshTokenDays = refreshTokenDays;
        this.cookieSecure = cookieSecure;
    }

    @PostMapping("/login")
    public AuthResponse login(
        @Valid @RequestBody LoginRequest body,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        AuthResult result = authService.login(
            body,
            request.getHeader("User-Agent"),
            request.getRemoteAddr()
        );
        setAuthCookies(response, result.rawRefreshToken());
        return result.response();
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(
        @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken,
        @CookieValue(name = XSRF_COOKIE_NAME, required = false) String xsrfCookie,
        @RequestHeader(name = XSRF_HEADER_NAME, required = false) String xsrfHeader,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        verifyCsrf(xsrfCookie, xsrfHeader);
        try {
            AuthResult result = authService.refresh(
                refreshToken,
                request.getHeader("User-Agent"),
                request.getRemoteAddr()
            );
            setAuthCookies(response, result.rawRefreshToken());
            return result.response();
        } catch (ApiException ex) {
            if (ex.getHttpStatus() == HttpStatus.UNAUTHORIZED) {
                clearAuthCookies(response);
            }
            throw ex;
        }
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
        @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken,
        @CookieValue(name = XSRF_COOKIE_NAME, required = false) String xsrfCookie,
        @RequestHeader(name = XSRF_HEADER_NAME, required = false) String xsrfHeader,
        HttpServletResponse response
    ) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            verifyCsrf(xsrfCookie, xsrfHeader);
            authService.logout(refreshToken);
        }
        clearAuthCookies(response);
    }

    private void setAuthCookies(HttpServletResponse response, String rawRefreshToken) {
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, rawRefreshToken)
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/api/v1/auth")
            .maxAge(Duration.ofDays(refreshTokenDays))
            .build();

        ResponseCookie xsrfCookie = ResponseCookie.from(XSRF_COOKIE_NAME, UUID.randomUUID().toString())
            .httpOnly(false)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ofDays(refreshTokenDays))
            .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, xsrfCookie.toString());
    }

    private void clearAuthCookies(HttpServletResponse response) {
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/api/v1/auth")
            .maxAge(0)
            .build();

        ResponseCookie xsrfCookie = ResponseCookie.from(XSRF_COOKIE_NAME, "")
            .httpOnly(false)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/")
            .maxAge(0)
            .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, xsrfCookie.toString());
    }

    private void verifyCsrf(String xsrfCookie, String xsrfHeader) {
        if (xsrfCookie == null || xsrfCookie.isBlank() || xsrfHeader == null || xsrfHeader.isBlank()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CSRF_INVALID", "Invalid CSRF token.");
        }
        boolean matches = MessageDigest.isEqual(
            xsrfCookie.getBytes(StandardCharsets.UTF_8),
            xsrfHeader.getBytes(StandardCharsets.UTF_8)
        );
        if (!matches) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CSRF_INVALID", "Invalid CSRF token.");
        }
    }
}
