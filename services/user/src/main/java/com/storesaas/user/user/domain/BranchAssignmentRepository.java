package com.storesaas.user.user.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchAssignmentRepository extends JpaRepository<BranchAssignment, UUID> {

    @Override
    @Query("SELECT b FROM BranchAssignment b WHERE b.id = :id")
    Optional<BranchAssignment> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM BranchAssignment b WHERE b.id = :id")
    boolean existsById(@Param("id") UUID id);

    List<BranchAssignment> findByUserProfileId(UUID userProfileId);

    List<BranchAssignment> findByUserProfileIdIn(Collection<UUID> userProfileIds);

    void deleteByUserProfileId(UUID userProfileId);
}
