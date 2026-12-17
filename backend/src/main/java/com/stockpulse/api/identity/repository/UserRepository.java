package com.stockpulse.api.identity.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import com.stockpulse.api.identity.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}


