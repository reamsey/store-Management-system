package com.storesaas.inventory.location.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface WarehouseLocationRepository extends JpaRepository<WarehouseLocation, UUID> {

    @Override
    @Query("SELECT l FROM WarehouseLocation l WHERE l.id = :id")
    Optional<WarehouseLocation> findById(@Param("id") UUID id);

    boolean existsByCodeIgnoreCase(String code);

    Optional<WarehouseLocation> findFirstByBranchIdAndDefaultLocationTrue(UUID branchId);

    Optional<WarehouseLocation> findFirstByBranchIdOrderByCreatedAtAsc(UUID branchId);

    @Query("SELECT l FROM WarehouseLocation l WHERE (:branchId IS NULL OR l.branchId = :branchId)")
    Page<WarehouseLocation> search(@Param("branchId") UUID branchId, Pageable pageable);
}
