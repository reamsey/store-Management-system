package com.storesaas.productservice.product.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    @Override
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Product p WHERE p.id = :id")
    boolean existsById(@Param("id") UUID id);

    boolean existsByCategoryId(UUID categoryId);

    boolean existsByBrandId(UUID brandId);

    @Query("""
            SELECT p FROM Product p
            WHERE (:categoryId IS NULL OR p.categoryId = :categoryId)
              AND (:active IS NULL OR p.active = :active)
              AND (:filterName = false OR LOWER(p.name) LIKE :namePattern)
              AND (:filterSku = false OR EXISTS (
                    SELECT 1 FROM ProductVariant v
                    WHERE v.productId = p.id
                      AND LOWER(v.sku) LIKE :skuPattern
              ))
              AND (:filterBarcode = false OR EXISTS (
                    SELECT 1 FROM Barcode b
                    JOIN ProductVariant v ON v.id = b.variantId
                    WHERE v.productId = p.id
                      AND LOWER(b.code) LIKE :barcodePattern
              ))
              AND (:filterQuery = false OR (
                    LOWER(p.name) LIKE :queryPattern
                    OR EXISTS (
                        SELECT 1 FROM ProductVariant v
                        WHERE v.productId = p.id
                          AND LOWER(v.sku) LIKE :queryPattern
                    )
                    OR EXISTS (
                        SELECT 1 FROM Barcode b
                        JOIN ProductVariant v ON v.id = b.variantId
                        WHERE v.productId = p.id
                          AND LOWER(b.code) LIKE :queryPattern
                    )
              ))
            """)
    Page<Product> search(
            @Param("filterQuery") boolean filterQuery,
            @Param("queryPattern") String queryPattern,
            @Param("filterName") boolean filterName,
            @Param("namePattern") String namePattern,
            @Param("filterSku") boolean filterSku,
            @Param("skuPattern") String skuPattern,
            @Param("filterBarcode") boolean filterBarcode,
            @Param("barcodePattern") String barcodePattern,
            @Param("categoryId") UUID categoryId,
            @Param("active") Boolean active,
            Pageable pageable);
}
