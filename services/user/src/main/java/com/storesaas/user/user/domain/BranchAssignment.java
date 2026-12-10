package com.storesaas.user.user.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Assignment linking a {@link UserProfile} to a store branch within the same {@code business_id}.
 */
@Entity
@Table(name = "branch_assignments")
public class BranchAssignment extends TenantBaseEntity {

    @Column(name = "user_profile_id", nullable = false)
    private UUID userProfileId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "primary_branch", nullable = false)
    private boolean primaryBranch;

    public UUID getUserProfileId() {
        return userProfileId;
    }

    public void setUserProfileId(UUID userProfileId) {
        this.userProfileId = userProfileId;
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public boolean isPrimaryBranch() {
        return primaryBranch;
    }

    public void setPrimaryBranch(boolean primaryBranch) {
        this.primaryBranch = primaryBranch;
    }
}
