package com.storesaas.notification.inbox.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Query("SELECT n FROM Notification n WHERE n.id = :id")
    Optional<Notification> findScopedById(@Param("id") UUID id);

    @Query("""
            SELECT n FROM Notification n
            WHERE (:unreadOnly = false OR n.readFlag = false)
            """)
    Page<Notification> findFiltered(@Param("unreadOnly") boolean unreadOnly, Pageable pageable);

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.readFlag = false")
    long countUnread();

    @Modifying
    @Query("UPDATE Notification n SET n.readFlag = true, n.readAt = :readAt WHERE n.businessId = :businessId AND n.readFlag = false")
    int markAllRead(@Param("businessId") String businessId, @Param("readAt") Instant readAt);
}
