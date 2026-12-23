package com.stockpulse.api.common.security;

import com.stockpulse.api.identity.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class PermissionHeaderFilter extends OncePerRequestFilter {

    private static final String HEADER_NAME = "X-Permissions-Version";

    private final UserRepository userRepository;

    public PermissionHeaderFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            Optional<Integer> version = userRepository.findActivePermissionsVersionById(user.userId());
            if (version.isPresent()) {
                response.setHeader(HEADER_NAME, String.valueOf(version.get()));
            } else {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
