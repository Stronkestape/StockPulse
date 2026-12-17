package com.stockpulse.api.identity.repository;

import com.stockpulse.api.identity.domain.UserWarehouseRole;
import com.stockpulse.api.identity.domain.UserWarehouseRoleId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserWarehouseRoleRepository extends JpaRepository<UserWarehouseRole, UserWarehouseRoleId> {
    List<UserWarehouseRole> findAllByUserId(Long userId);
    Optional<UserWarehouseRole> findByUserIdAndWarehouseId(Long userId, Long warehouseId);
}
