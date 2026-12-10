package com.storesaas.referencedata.status.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StatusRepository extends JpaRepository<Status, UUID> {

    boolean existsByDomainIgnoreCaseAndCodeIgnoreCase(String domain, String code);

    boolean existsByDomainIgnoreCaseAndCodeIgnoreCaseAndIdNot(String domain, String code, UUID id);

    List<Status> findAllByOrderByDomainAscSortOrderAscCodeAsc();

    List<Status> findByDomainIgnoreCaseOrderBySortOrderAscCodeAsc(String domain);
}
