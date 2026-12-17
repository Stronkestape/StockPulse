package com.stockpulse.api.identity.domain;

public enum Permission {
    INVENTORY_READ("inventory:read"),
    INVENTORY_MOVE("inventory:move"),
    INVENTORY_ADJUST("inventory:adjust"),
    PRODUCTS_WRITE("products:write"), 
    PARTNERS_WRITE("partners:write"), 
    ORDERS_READ("orders:read"),
    ORDERS_CREATE("orders:create"), 
    ORDERS_APPROVE("orders:approve"), 
    ORDERS_FULFILL("orders:fulfill");

    private final String code;

    Permission(String code) {
        this.code=code;
    }

    public String code() {
        return code;
    }


}
