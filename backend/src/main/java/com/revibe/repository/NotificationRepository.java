package com.revibe.repository;

import com.revibe.entity.Notification;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query(value = "select n from Notification n where n.user.id = :userId order by n.createdAt desc, n.id desc",
            countQuery = "select count(n) from Notification n where n.user.id = :userId")
    Page<Notification> findForUser(@Param("userId") Long userId, Pageable pageable);

    @Query("select count(n) from Notification n where n.user.id = :userId and n.readAt is null")
    long countUnread(@Param("userId") Long userId);

    @Query("select n from Notification n where n.id = :id and n.user.id = :userId")
    Optional<Notification> findByIdForUser(@Param("id") Long id, @Param("userId") Long userId);

    @Modifying(clearAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.user.id = :userId and n.readAt is null")
    int markAllRead(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
