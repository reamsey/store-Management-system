package com.storesaas.partner.contact.domain;

import com.storesaas.partner.common.domain.PartnerType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContactPersonRepository extends JpaRepository<ContactPerson, UUID> {

    @Override
    @Query("SELECT p FROM ContactPerson p WHERE p.id = :id")
    Optional<ContactPerson> findById(@Param("id") UUID id);

    @Query("""
            SELECT p FROM ContactPerson p
            WHERE p.partnerType = :partnerType
              AND p.partnerId = :partnerId
            ORDER BY p.primaryContact DESC, p.name ASC
            """)
    List<ContactPerson> findByPartner(
            @Param("partnerType") PartnerType partnerType,
            @Param("partnerId") UUID partnerId);
}
