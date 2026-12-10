package com.storesaas.subscription.subscription.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    @Override
    @Query("SELECT s FROM Subscription s WHERE s.id = :id")
    Optional<Subscription> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM Subscription s WHERE s.id = :id")
    boolean existsById(@Param("id") UUID id);

    @Query("SELECT s FROM Subscription s WHERE s.businessId = :businessId")
    Optional<Subscription> findByBusinessId(@Param("businessId") String businessId);

    @Query("""
            SELECT s FROM Subscription s
            WHERE s.status IN :statuses
              AND s.currentPeriodEnd <= :cutoff
              AND s.currentPeriodEnd >= :now
            """)
    List<Subscription> findExpiringBetween(
            @Param("statuses") Collection<SubscriptionStatus> statuses,
            @Param("now") Instant now,
            @Param("cutoff") Instant cutoff);

    @Query("""
            SELECT s FROM Subscription s
            WHERE (:status IS NULL OR s.status = :status)
            """)
    Page<Subscription> findAllFiltered(@Param("status") SubscriptionStatus status, Pageable pageable);
}
