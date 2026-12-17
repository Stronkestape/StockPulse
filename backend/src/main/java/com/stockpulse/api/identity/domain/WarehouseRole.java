package com.stockpulse.api.identity.domain;

import java.util.Set;

public enum WarehouseRole {
    VIEWER(Set.of(
        Permission.INVENTORY_READ
    )),
    OPERATOR(Set.of(
        Permission.INVENTORY_READ,
        Permission.INVENTORY_MOVE
    )),
    MANAGER(Set.of(
        Permission.INVENTORY_READ
    ));

    private final Set<Permission> permissions;

    WarehouseRole(Set<Permission> permissions) {
        this.permissions=permissions;
    }
    
    public Set<Permission> permissions() {
        return permissions;
    }


}
