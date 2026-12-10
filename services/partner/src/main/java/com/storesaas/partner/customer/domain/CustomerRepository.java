package com.storesaas.partner.customer.domain;

import com.storesaas.partner.common.domain.PartnerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    @Override
    @Query("SELECT c FROM Customer c WHERE c.id = :id")
    Optional<Customer> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Customer c WHERE c.id = :id")
    boolean existsById(@Param("id") UUID id);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            SELECT c FROM Customer c
            WHERE (:status IS NULL OR c.status = :status)
              AND (:filterQuery = false OR (
                    LOWER(c.code) LIKE :queryPattern
                    OR LOWER(c.name) LIKE :queryPattern
                    OR LOWER(COALESCE(c.phone, '')) LIKE :queryPattern
              ))
            """)
    Page<Customer> search(
            @Param("status") PartnerStatus status,
            @Param("filterQuery") boolean filterQuery,
            @Param("queryPattern") String queryPattern,
            Pageable pageable);
}
