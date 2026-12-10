package com.storesaas.business.business.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BusinessRepository extends JpaRepository<Business, UUID> {

    Optional<Business> findByBusinessId(String businessId);

    boolean existsByOwnerEmailIgnoreCase(String ownerEmail);

    Page<Business> findByStatus(BusinessStatus status, Pageable pageable);
}
