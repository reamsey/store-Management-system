package com.storesaas.accesscontrol.role.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    @Override
    @Query("SELECT r FROM Role r WHERE r.id = :id")
    Optional<Role> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Role r WHERE r.id = :id")
    boolean existsById(@Param("id") UUID id);

    Optional<Role> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            SELECT r FROM Role r
            WHERE (:active IS NULL OR r.active = :active)
              AND (:filterQuery = false OR (
                    LOWER(r.code) LIKE :queryPattern
                    OR LOWER(r.name) LIKE :queryPattern
              ))
            """)
    Page<Role> search(
            @Param("active") Boolean active,
            @Param("filterQuery") boolean filterQuery,
            @Param("queryPattern") String queryPattern,
            Pageable pageable);
}
