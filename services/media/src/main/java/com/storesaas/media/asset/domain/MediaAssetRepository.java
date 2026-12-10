package com.storesaas.media.asset.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

    @Override
    @Query("SELECT m FROM MediaAsset m WHERE m.id = :id")
    Optional<MediaAsset> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END FROM MediaAsset m WHERE m.id = :id")
    boolean existsById(@Param("id") UUID id);

    @Query("""
            SELECT m FROM MediaAsset m
            WHERE m.status <> com.storesaas.media.asset.domain.MediaStatus.DELETED
              AND (:ownerType IS NULL OR UPPER(m.ownerType) = UPPER(:ownerType))
              AND (:ownerId IS NULL OR m.ownerId = :ownerId)
            """)
    Page<MediaAsset> search(
            @Param("ownerType") String ownerType,
            @Param("ownerId") UUID ownerId,
            Pageable pageable);
}
