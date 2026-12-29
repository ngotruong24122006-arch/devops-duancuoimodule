package com.olp.notificationservice.repository;

import com.olp.notificationservice.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventIdAndUserId(String eventId, Long userId);

    Page<Notification> findByUserId(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndReadAtIsNull(Long userId, Pageable pageable);

    long countByUserIdAndReadAtIsNull(Long userId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.userId = :userId and n.readAt is null")
    int markAllRead(@Param("userId") Long userId, @Param("now") Instant now);

    /** SKIP LOCKED: nhiều instance cùng chạy job gửi mail mà không gửi trùng. */
    @Query(value = "select * from notifications where email_status = 'PENDING' and next_retry_at <= :now "
            + "order by next_retry_at limit :batch for update skip locked", nativeQuery = true)
    List<Notification> lockDueEmails(@Param("now") Instant now, @Param("batch") int batch);
}
