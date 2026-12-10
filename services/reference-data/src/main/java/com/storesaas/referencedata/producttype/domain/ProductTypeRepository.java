package com.storesaas.referencedata.producttype.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductTypeRepository extends JpaRepository<ProductType, UUID> {

    Optional<ProductType> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    List<ProductType> findAllByOrderByCodeAsc();

    List<ProductType> findByActiveTrueOrderByCodeAsc();
}
