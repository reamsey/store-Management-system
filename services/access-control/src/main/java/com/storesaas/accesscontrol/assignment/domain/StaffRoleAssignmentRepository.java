package com.storesaas.accesscontrol.assignment.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffRoleAssignmentRepository extends JpaRepository<StaffRoleAssignment, UUID> {

    @Override
    @Query("SELECT a FROM StaffRoleAssignment a WHERE a.id = :id")
    Optional<StaffRoleAssignment> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END FROM StaffRoleAssignment a WHERE a.id = :id")
    boolean existsById(@Param("id") UUID id);

    List<StaffRoleAssignment> findByUserId(String userId);

    @Query("""
            SELECT a FROM StaffRoleAssignment a
            JOIN FETCH a.role r
            WHERE a.userId = :userId
              AND a.active = true
              AND r.active = true
              AND (:branchId IS NULL OR a.branchId IS NULL OR a.branchId = :branchId)
            """)
    List<StaffRoleAssignment> findEffectiveAssignments(
            @Param("userId") String userId,
            @Param("branchId") UUID branchId);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM StaffRoleAssignment a
            WHERE a.userId = :userId
              AND a.role.id = :roleId
              AND a.active = true
              AND ((:branchId IS NULL AND a.branchId IS NULL) OR a.branchId = :branchId)
            """)
    boolean existsActiveAssignment(
            @Param("userId") String userId,
            @Param("roleId") UUID roleId,
            @Param("branchId") UUID branchId);

    @Query("""
            SELECT a FROM StaffRoleAssignment a
            WHERE (:userId IS NULL OR a.userId = :userId)
              AND (:active IS NULL OR a.active = :active)
            """)
    Page<StaffRoleAssignment> search(
            @Param("userId") String userId,
            @Param("active") Boolean active,
            Pageable pageable);
}
