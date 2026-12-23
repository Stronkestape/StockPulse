package com.stockpulse.api.identity.web.dto;

import java.util.List;
import java.util.Map;


public record PermissionResponse(
    int permissionsVersion,
    boolean globalAdmin,
    Map<Long, List<String>> warehousePermissions
) {}
