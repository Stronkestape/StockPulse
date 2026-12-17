package com.stockpulse.api.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "is_global_admin", nullable = false)
    private boolean isGlobalAdmin = false;

    @Column(name = "permissions_version", nullable = false)
    private int permissionsVersion = 1;

    @Column(name = "primary_warehouse_id")
    private Long primaryWarehouseId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(String email, String fullName, String passwordHash, boolean isGlobalAdmin, Long primaryWarehouseId) {
        Instant now = Instant.now();
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.fullName = fullName.trim();
        this.passwordHash = passwordHash;
        this.isActive = true;
        this.isGlobalAdmin = isGlobalAdmin;
        this.permissionsVersion = 1;
        this.primaryWarehouseId = primaryWarehouseId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return isActive;
    }

    public boolean isGlobalAdmin() {
        return isGlobalAdmin;
    }

    public int getPermissionsVersion() {
        return permissionsVersion;
    }

    public Long getPrimaryWarehouseId() {
        return primaryWarehouseId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void bumpPermissionsVersion() {
        this.permissionsVersion++;
        this.updatedAt = Instant.now();
    }

    public void setActive(boolean active) {
        this.isActive = active;
        this.updatedAt = Instant.now();
    }
}
