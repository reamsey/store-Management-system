package com.storesaas.payment.payment.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    @Override
    @Query("SELECT p FROM Payment p WHERE p.id = :id")
    Optional<Payment> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Payment p WHERE p.id = :id")
    boolean existsById(@Param("id") UUID id);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            SELECT p FROM Payment p
            WHERE (:status IS NULL OR p.status = :status)
              AND (:method IS NULL OR p.method = :method)
              AND (:referenceId IS NULL OR p.referenceId = :referenceId)
            """)
    Page<Payment> search(
            @Param("status") PaymentStatus status,
            @Param("method") PaymentMethod method,
            @Param("referenceId") UUID referenceId,
            Pageable pageable);
}
