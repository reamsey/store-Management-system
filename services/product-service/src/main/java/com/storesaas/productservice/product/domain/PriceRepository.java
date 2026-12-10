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

public interface PriceRepository extends JpaRepository<Price, UUID> {

    @Override
    @Query("SELECT p FROM Price p WHERE p.id = :id")
    Optional<Price> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Price p WHERE p.id = :id")
    boolean existsById(@Param("id") UUID id);

    List<Price> findByVariantId(UUID variantId);

    List<Price> findByVariantIdIn(Collection<UUID> variantIds);

    Page<Price> findByVariantId(UUID variantId, Pageable pageable);

    boolean existsByVariantIdAndCurrencyIgnoreCase(UUID variantId, String currency);

    boolean existsByVariantIdAndCurrencyIgnoreCaseAndIdNot(UUID variantId, String currency, UUID id);
}
