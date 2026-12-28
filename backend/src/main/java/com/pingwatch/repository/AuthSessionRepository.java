package com.pingwatch.repository;

import com.pingwatch.entity.AuthSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthSessionRepository extends JpaRepository<AuthSession, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AuthSession s where s.id = :id")
    Optional<AuthSession> findByIdForUpdate(@Param("id") long id);

    @Modifying
    @Query("update AuthSession s set s.revokedAt = :now where s.id = :id and s.revokedAt is null")
    int revokeById(@Param("id") long id, @Param("now") LocalDateTime now);

    @Modifying
    @Query("update AuthSession s set s.revokedAt = :now where s.user.id = :userId and s.revokedAt is null")
    int revokeAllByUserId(@Param("userId") long userId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("delete from AuthSession s where s.expiresAt < :now or s.revokedAt < :revokedBefore")
    int deleteExpiredOrRevoked(@Param("now") LocalDateTime now, @Param("revokedBefore") LocalDateTime revokedBefore);
}
