package com.pingwatch.repository;

import com.pingwatch.dto.Views.RefreshTokenRef;
import com.pingwatch.entity.AuthRefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthRefreshTokenRepository extends JpaRepository<AuthRefreshToken, Long> {
    @Query("""
        select new com.pingwatch.dto.Views$RefreshTokenRef(t.id, s.id, s.user.id)
        from AuthRefreshToken t join t.session s
        where t.tokenHash = :tokenHash
        """)
    Optional<RefreshTokenRef> findRefByTokenHash(@Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AuthRefreshToken t where t.id = :id")
    Optional<AuthRefreshToken> findByIdForUpdate(@Param("id") long id);

    @Modifying
    @Query("update AuthRefreshToken t set t.revokedAt = :now where t.session.id = :sessionId and t.revokedAt is null")
    int revokeBySessionId(@Param("sessionId") long sessionId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
        update AuthRefreshToken t
        set t.revokedAt = :now
        where t.session.id in (select s.id from AuthSession s where s.user.id = :userId)
          and t.revokedAt is null
        """)
    int revokeAllByUserId(@Param("userId") long userId, @Param("now") LocalDateTime now);
}
