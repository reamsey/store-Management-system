package com.storesaas.productservice.product.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BarcodeRepository extends JpaRepository<Barcode, UUID> {

    @Override
    @Query("SELECT b FROM Barcode b WHERE b.id = :id")
    Optional<Barcode> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Barcode b WHERE b.id = :id")
    boolean existsById(@Param("id") UUID id);

    Optional<Barcode> findByCodeIgnoreCase(String code);

    List<Barcode> findByVariantId(UUID variantId);

    List<Barcode> findByVariantIdIn(Collection<UUID> variantIds);

    Page<Barcode> findByVariantId(UUID variantId, Pageable pageable);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}
