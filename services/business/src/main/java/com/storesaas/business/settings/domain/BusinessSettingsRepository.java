package com.storesaas.business.settings.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface BusinessSettingsRepository extends JpaRepository<BusinessSettings, UUID> {

    @Override
    @Query("SELECT s FROM BusinessSettings s WHERE s.id = :id")
    Optional<BusinessSettings> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM BusinessSettings s WHERE s.id = :id")
    boolean existsById(@Param("id") UUID id);

    Optional<BusinessSettings> findByBusinessId(String businessId);
}
