package com.storesaas.accesscontrol.staff.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

/**
 * Local read projection of staff profiles synchronized from {@code user.created.v1} and {@code user.disabled.v1}.
 */
@Entity
@Table(
        name = "staff_members",
        uniqueConstraints = @UniqueConstraint(name = "uq_staff_members_business_kc", columnNames = {"business_id", "keycloak_user_id"})
)
public class StaffMember extends TenantBaseEntity {

    @Column(name = "user_profile_id")
    private UUID userProfileId;

    @Column(name = "keycloak_user_id", nullable = false, length = 128)
    private String keycloakUserId;

    @Column(name = "username", nullable = false, length = 120)
    private String username;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "email", nullable = false, length = 200)
    private String email;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";

    public UUID getUserProfileId() {
        return userProfileId;
    }

    public void setUserProfileId(UUID userProfileId) {
        this.userProfileId = userProfileId;
    }

    public String getKeycloakUserId() {
        return keycloakUserId;
    }

    public void setKeycloakUserId(String keycloakUserId) {
        this.keycloakUserId = keycloakUserId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
