package com.stockpulse.api.identity.domain;

import java.io.Serializable;
import java.util.Objects;

public class UserWarehouseRoleId implements Serializable {

    private Long userId;
    private Long warehouseId;

    public UserWarehouseRoleId() {
    }

    public UserWarehouseRoleId(Long userId, Long warehouseId) {
        this.userId = userId;
        this.warehouseId = warehouseId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserWarehouseRoleId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(warehouseId, that.warehouseId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, warehouseId);
    }
}
