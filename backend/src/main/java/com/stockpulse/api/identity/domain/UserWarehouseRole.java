package com.stockpulse.api.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_warehouse_roles")
@IdClass(UserWarehouseRoleId.class)
public class UserWarehouseRole {

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Id
    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 32)
    private WarehouseRole role;

    protected UserWarehouseRole() {
    }

    public UserWarehouseRole(Long userId, Long warehouseId, WarehouseRole role) {
        this.userId = userId;
        this.warehouseId = warehouseId;
        this.role = role;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public WarehouseRole getRole() {
        return role;
    }

    public void changeRole(WarehouseRole role) {
        this.role = role;
    }
}
