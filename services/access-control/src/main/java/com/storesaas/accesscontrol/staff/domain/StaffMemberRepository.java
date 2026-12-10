package com.storesaas.accesscontrol.staff.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StaffMemberRepository extends JpaRepository<StaffMember, UUID> {

    @Override
    @Query("SELECT s FROM StaffMember s WHERE s.id = :id")
    Optional<StaffMember> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM StaffMember s WHERE s.id = :id")
    boolean existsById(@Param("id") UUID id);

    Optional<StaffMember> findByKeycloakUserId(String keycloakUserId);

    @Query("""
            SELECT s FROM StaffMember s
            WHERE (:status IS NULL OR UPPER(s.status) = UPPER(:status))
              AND (:filterQuery = false OR (
                    LOWER(s.username) LIKE :queryPattern
                    OR LOWER(s.name) LIKE :queryPattern
                    OR LOWER(s.email) LIKE :queryPattern
              ))
            """)
    Page<StaffMember> search(
            @Param("status") String status,
            @Param("filterQuery") boolean filterQuery,
            @Param("queryPattern") String queryPattern,
            Pageable pageable);
}
