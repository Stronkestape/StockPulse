package com.stockpulse.api.identity.repository;

import com.stockpulse.api.identity.domain.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query("SELECT u.permissionsVersion FROM User u WHERE u.id = :id AND u.isActive = true")
    Optional<Integer> findActivePermissionsVersionById(@Param("id") Long id);
}
