package com.stockpulse.api.identity.domain;

import java.util.Set;

public enum WarehouseRole {
    VIEWER(Set.of(
        Permission.INVENTORY_READ,
        Permission.ORDERS_READ
    )),
    OPERATOR(Set.of(
        Permission.INVENTORY_READ,
        Permission.INVENTORY_MOVE,
        Permission.ORDERS_READ,
        Permission.ORDERS_CREATE,
        Permission.ORDERS_FULFILL
    )),
    MANAGER(Set.of(
        Permission.INVENTORY_READ,
        Permission.INVENTORY_MOVE,
        Permission.INVENTORY_ADJUST,
        Permission.PRODUCTS_WRITE,
        Permission.PARTNERS_WRITE,
        Permission.ORDERS_READ,
        Permission.ORDERS_CREATE,
        Permission.ORDERS_APPROVE,
        Permission.ORDERS_FULFILL
    ));

    private final Set<Permission> permissions;

    WarehouseRole(Set<Permission> permissions) {
        this.permissions=permissions;
    }
    
    public Set<Permission> permissions() {
        return permissions;
    }


}
