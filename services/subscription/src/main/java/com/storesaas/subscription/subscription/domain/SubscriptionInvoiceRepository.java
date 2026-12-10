package com.storesaas.subscription.subscription.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionInvoiceRepository extends JpaRepository<SubscriptionInvoice, UUID> {

    @Override
    @Query("SELECT i FROM SubscriptionInvoice i WHERE i.id = :id")
    Optional<SubscriptionInvoice> findById(@Param("id") UUID id);

    List<SubscriptionInvoice> findBySubscriptionIdOrderByIssuedAtDesc(UUID subscriptionId);
}
