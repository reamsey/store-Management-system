package com.storesaas.partner.supplier.domain;

import com.storesaas.partner.common.domain.PartnerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    @Override
    @Query("SELECT s FROM Supplier s WHERE s.id = :id")
    Optional<Supplier> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM Supplier s WHERE s.id = :id")
    boolean existsById(@Param("id") UUID id);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            SELECT s FROM Supplier s
            WHERE (:status IS NULL OR s.status = :status)
              AND (:filterQuery = false OR (
                    LOWER(s.code) LIKE :queryPattern
                    OR LOWER(s.name) LIKE :queryPattern
                    OR LOWER(COALESCE(s.phone, '')) LIKE :queryPattern
              ))
            """)
    Page<Supplier> search(
            @Param("status") PartnerStatus status,
            @Param("filterQuery") boolean filterQuery,
            @Param("queryPattern") String queryPattern,
            Pageable pageable);
}
