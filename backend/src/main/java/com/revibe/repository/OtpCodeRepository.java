package com.revibe.repository;

import com.revibe.entity.OtpCode;
import com.revibe.enums.OtpChannel;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

    Optional<OtpCode> findFirstByUserIdAndChannelOrderByCreatedAtDescIdDesc(Long userId, OtpChannel channel);

    long countByUserIdAndChannelAndCreatedAtAfter(Long userId, OtpChannel channel, LocalDateTime after);

    /** How many SMS went to one phone number (whatever account asked), so nobody can spam a stranger's phone. */
    long countByUser_PhoneAndChannelAndCreatedAtAfter(String phone, OtpChannel channel, LocalDateTime after);

    @Modifying
    @Query("update OtpCode o set o.used = true where o.user.id = :userId and o.channel = :channel and o.used = false")
    int invalidateActive(@Param("userId") Long userId, @Param("channel") OtpChannel channel);

    @Modifying
    @Query("delete from OtpCode o where o.user.id = :userId and o.createdAt < :before")
    int deleteOlderThan(@Param("userId") Long userId, @Param("before") LocalDateTime before);
}
