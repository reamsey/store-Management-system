package com.storesaas.user.user.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    @Override
    @Query("SELECT u FROM UserProfile u WHERE u.id = :id")
    Optional<UserProfile> findById(@Param("id") UUID id);

    @Override
    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM UserProfile u WHERE u.id = :id")
    boolean existsById(@Param("id") UUID id);

    Optional<UserProfile> findByKeycloakUserId(String keycloakUserId);

    @Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN TRUE ELSE FALSE END FROM user_profiles WHERE LOWER(email) = LOWER(:email)", nativeQuery = true)
    boolean existsGloballyByEmail(@Param("email") String email);

    @Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN TRUE ELSE FALSE END FROM user_profiles WHERE LOWER(username) = LOWER(:username)", nativeQuery = true)
    boolean existsGloballyByUsername(@Param("username") String username);

    @Query("""
            SELECT u FROM UserProfile u
            WHERE (:status IS NULL OR u.status = :status)
              AND (:filterQuery = false OR (
                    LOWER(u.name) LIKE :queryPattern
                    OR LOWER(u.username) LIKE :queryPattern
                    OR LOWER(u.email) LIKE :queryPattern
              ))
            """)
    Page<UserProfile> search(
            @Param("status") UserStatus status,
            @Param("filterQuery") boolean filterQuery,
            @Param("queryPattern") String queryPattern,
            Pageable pageable);
}
