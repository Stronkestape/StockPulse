package com.stockpulse.api.identity.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stockpulse.api.common.security.AuthenticatedUser;
import com.stockpulse.api.identity.service.PermissionService;
import com.stockpulse.api.identity.web.dto.PermissionResponse;
import com.stockpulse.api.identity.web.dto.UserSummary;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {
    
    private final PermissionService permissionService;
    
    public MeController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    public UserSummary me(@AuthenticationPrincipal AuthenticatedUser principal){
        return permissionService.getCurrentUserSummary(principal.userId());
    }

    @GetMapping("/permissions")
    public PermissionResponse permissions(@AuthenticationPrincipal AuthenticatedUser principal) {
        return permissionService.getPermissionForUser(principal.userId());
    }

}
